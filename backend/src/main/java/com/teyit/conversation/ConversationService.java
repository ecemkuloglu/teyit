package com.teyit.conversation;

import com.teyit.account.AccountFacts;
import com.teyit.account.DebtAccount;
import com.teyit.account.DebtAccountRepository;
import com.teyit.audit.AuditEventType;
import com.teyit.audit.AuditLog;
import com.teyit.handoff.HandoffDetector;
import com.teyit.handoff.HandoffReason;
import com.teyit.handoff.HandoffService;
import com.teyit.handoff.HandoffSummary;
import com.teyit.identity.IdentityGate;
import com.teyit.identity.IdentityStatus;
import com.teyit.llm.LlmClient;
import com.teyit.llm.LlmMessage;
import com.teyit.llm.LlmMessage.Role;
import com.teyit.llm.LlmRequest;
import com.teyit.rules.InstallmentPlanner;
import com.teyit.rules.PlanFacts;
import com.teyit.verification.Check;
import com.teyit.verification.ResponseVerifier;
import com.teyit.verification.SourceFacts;
import com.teyit.verification.VerificationResult;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Konuşma akışı.
 *
 * <ol>
 *   <li>Devredilmiş konuşmada asistan cevap vermez, temsilciyi beklediğini söyler.</li>
 *   <li>Müşteri insan isterse ya da hassas bir durumdaysa konuşma hemen temsilciye devredilir.</li>
 *   <li>Kimlik doğrulanana kadar mesajlar kimlik kapısına gider; LLM çağrılmaz, rakamlar gizlenerek saklanır.</li>
 *   <li>Kimlik doğrulandıktan sonra: LLM taslağı → doğrulama. Geçmezse LLM'e neyin yanlış olduğu
 *       söylenip bir kez daha denenir. İkinci taslak da geçmezse konuşma özetiyle temsilciye devredilir.
 *       Doğrulanmamış taslak hiçbir durumda müşteriye gitmez.</li>
 * </ol>
 */
@Service
public class ConversationService {

    /** Doğrulamadan geçmeyen taslaktan sonra LLM'e verilen ek deneme sayısı. */
    static final int RETRIES = 1;

    private static final int SUMMARY_MESSAGES = 6;

    private final ConversationRepository conversations;
    private final ChatMessageRepository messages;
    private final DebtAccountRepository accounts;
    private final IdentityGate identity;
    private final InstallmentPlanner planner;
    private final HandoffDetector handoffDetector;
    private final HandoffService handoffs;
    private final LlmClient llm;
    private final ResponseVerifier verifier;
    private final AuditLog audit;
    private final Clock clock;

    public ConversationService(ConversationRepository conversations, ChatMessageRepository messages,
            DebtAccountRepository accounts, IdentityGate identity, InstallmentPlanner planner,
            HandoffDetector handoffDetector, HandoffService handoffs, LlmClient llm, ResponseVerifier verifier,
            AuditLog audit, Clock clock) {
        this.conversations = conversations;
        this.messages = messages;
        this.accounts = accounts;
        this.identity = identity;
        this.planner = planner;
        this.handoffDetector = handoffDetector;
        this.handoffs = handoffs;
        this.llm = llm;
        this.verifier = verifier;
        this.audit = audit;
        this.clock = clock;
    }

    public record Started(UUID id, String greeting) {
    }

    /**
     * Müşteriye giden cevap.
     *
     * @param blocked   bu turda en az bir LLM taslağı doğrulamadan geçemediyse true
     * @param identity  konuşmanın kimlik durumu
     * @param handedOff konuşma temsilciye devredildiyse true
     */
    public record Reply(String text, boolean blocked, IdentityStatus identity, boolean handedOff) {
    }

    @Transactional
    public Started start(Long accountId) {
        DebtAccount account = accounts.findById(accountId)
                .orElseThrow(() -> new NotFoundException("Borç kaydı bulunamadı: " + accountId));
        Conversation conversation = conversations.save(new Conversation(account.getId(), clock.instant()));
        UUID id = conversation.getId();
        audit.record(id, AuditEventType.CONVERSATION_STARTED, Map.of("accountId", account.getId()));
        sendFixed(id, IdentityGate.GREETING);
        return new Started(id, IdentityGate.GREETING);
    }

    @Transactional
    public Reply handle(UUID conversationId, String userText) {
        Conversation conversation = conversations.findById(conversationId)
                .orElseThrow(() -> new NotFoundException("Konuşma bulunamadı: " + conversationId));
        DebtAccount account = accounts.findById(conversation.getAccountId())
                .orElseThrow(() -> new IllegalStateException("Konuşmanın borç kaydı yok: " + conversationId));
        IdentityStatus status = conversation.getIdentityStatus();

        // Kimlik doğrulanmadan saklanan mesajlarda rakamlar gizlenir.
        saveUserMessage(conversationId, status == IdentityStatus.VERIFIED ? userText : IdentityGate.mask(userText));

        if (conversation.isHandedOff()) {
            sendFixed(conversationId, HandoffService.WAITING_REPLY);
            return new Reply(HandoffService.WAITING_REPLY, false, status, true);
        }
        if (status == IdentityStatus.LOCKED) {
            sendFixed(conversationId, IdentityGate.LOCKED_REPLY);
            return new Reply(IdentityGate.LOCKED_REPLY, false, status, false);
        }

        Optional<HandoffReason> reason = handoffDetector.detect(userText);
        if (reason.isPresent()) {
            return handOff(conversation, account, reason.get(), null, List.of(), false);
        }

        return status == IdentityStatus.PENDING
                ? verifyIdentity(conversation, account, userText)
                : answer(conversation, account);
    }

    private Reply verifyIdentity(Conversation conversation, DebtAccount account, String userText) {
        UUID id = conversation.getId();
        IdentityGate.Attempt attempt = identity.attempt(account, userText, conversation.getFailedIdentityAttempts());
        conversation.updateIdentity(attempt.status(), attempt.failedAttempts());

        Map<String, Object> event = new LinkedHashMap<>();
        event.put("outcome", attempt.outcome());
        event.put("status", attempt.status());
        event.put("failedAttempts", attempt.failedAttempts());
        audit.record(id, AuditEventType.IDENTITY_CHECK, event);

        sendFixed(id, attempt.reply());
        return new Reply(attempt.reply(), false, attempt.status(), false);
    }

    private Reply answer(Conversation conversation, DebtAccount account) {
        UUID id = conversation.getId();
        SourceFacts facts = AccountFacts.of(account).merge(PlanFacts.of(planner.plansFor(account)));
        List<LlmMessage> history = messages.findByConversationIdOrderByIdAsc(id).stream()
                .map(ChatMessage::toLlmMessage)
                .toList();
        LlmRequest request = new LlmRequest(systemPrompt(facts), history, facts, null);

        String draft = null;
        VerificationResult result = null;
        for (int attempt = 0; attempt <= RETRIES; attempt++) {
            if (result != null) {
                request = request.withCorrection(correction(result));
            }
            draft = llm.complete(request);
            Map<String, Object> draftEvent = new LinkedHashMap<>();
            draftEvent.put("provider", llm.name());
            draftEvent.put("attempt", attempt + 1);
            draftEvent.put("text", draft);
            if (request.correction() != null) {
                draftEvent.put("correction", request.correction());
            }
            audit.record(id, AuditEventType.LLM_DRAFT, draftEvent);

            result = verifier.verify(draft, facts);
            audit.record(id, AuditEventType.VERIFICATION, Map.of(
                    "attempt", attempt + 1, "passed", result.passed(), "facts", facts, "checks", result.checks()));

            if (result.passed()) {
                boolean blocked = attempt > 0;
                messages.save(new ChatMessage(id, Role.ASSISTANT, draft, clock.instant()));
                audit.record(id, AuditEventType.REPLY_SENT,
                        Map.of("text", draft, "blocked", blocked, "source", "llm"));
                return new Reply(draft, blocked, IdentityStatus.VERIFIED, false);
            }
        }

        List<String> violations = result.violations().stream().map(ConversationService::describe).toList();
        return handOff(conversation, account, HandoffReason.VERIFICATION_FAILED, draft, violations, true);
    }

    private Reply handOff(Conversation conversation, DebtAccount account, HandoffReason reason,
            String blockedDraft, List<String> violations, boolean blocked) {
        UUID id = conversation.getId();
        HandoffSummary summary = new HandoffSummary(reason, conversation.getIdentityStatus().name(), account.getId(),
                account.getTotalDebt(), account.getDueDate(), recentMessages(id), blockedDraft, violations);

        String reply = handoffs.open(id, summary);
        conversation.markHandedOff(clock.instant());
        audit.record(id, AuditEventType.HANDOFF, summary);
        sendFixed(id, reply);
        return new Reply(reply, blocked, conversation.getIdentityStatus(), true);
    }

    private List<String> recentMessages(UUID conversationId) {
        List<ChatMessage> all = messages.findByConversationIdOrderByIdAsc(conversationId);
        return all.subList(Math.max(0, all.size() - SUMMARY_MESSAGES), all.size()).stream()
                .map(m -> (m.getRole() == Role.USER ? "Müşteri: " : "Asistan: ") + m.getText())
                .toList();
    }

    /** LLM'e ikinci denemede verilen not: hangi değerler neden reddedildi. */
    private static String correction(VerificationResult result) {
        return "Önceki taslağın doğrulamadan geçmedi:\n"
                + result.violations().stream().map(v -> "- " + describe(v)).collect(Collectors.joining("\n"))
                + "\nSadece izin verilen tutar, tarih ve taksit seçeneklerini kullan. Emin değilsen rakam verme.";
    }

    private static String describe(Check check) {
        return switch (check.problem()) {
            case NOT_IN_SOURCE -> "'" + check.text() + "' kaynakta yok";
            case PLAN_MISMATCH -> "'" + check.text() + "' konuşulan plana ait değil (" + check.sourceLabel() + ")";
        };
    }

    private void saveUserMessage(UUID conversationId, String text) {
        messages.save(new ChatMessage(conversationId, Role.USER, text, clock.instant()));
        audit.record(conversationId, AuditEventType.USER_MESSAGE, Map.of("text", text));
    }

    /** Sabit metinli cevap: müşteri verisi içermez, LLM'den geçmez. */
    private void sendFixed(UUID conversationId, String text) {
        messages.save(new ChatMessage(conversationId, Role.ASSISTANT, text, clock.instant()));
        audit.record(conversationId, AuditEventType.REPLY_SENT,
                Map.of("text", text, "blocked", false, "source", "fixed"));
    }

    private static String systemPrompt(SourceFacts facts) {
        String amounts = facts.amounts().entrySet().stream()
                .map(e -> "- " + e.getKey() + ": " + e.getValue().toPlainString() + " TL")
                .collect(Collectors.joining("\n"));
        String dates = facts.dates().entrySet().stream()
                .map(e -> "- " + e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining("\n"));
        String counts = facts.installmentCounts().keySet().stream()
                .map(label -> "- " + label)
                .collect(Collectors.joining("\n"));
        return """
                Bir bankanın tahsilat asistanısın. Türkçe, kibar ve kısa konuş.
                Müşterinin kimliği doğrulandı.
                Sadece aşağıdaki tutar, tarih ve taksit seçeneklerini kullanabilirsin.
                Hesap yapma; indirim, başka bir taksit sayısı ya da yeni bir rakam önerme.
                Tutarlar:
                %s
                Tarihler:
                %s
                Taksit seçenekleri:
                %s
                """.formatted(amounts, dates, counts);
    }
}
