package com.teyit.conversation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.teyit.account.DebtAccount;
import com.teyit.account.DebtAccountRepository;
import com.teyit.handoff.HandoffService;
import com.teyit.identity.IdentityGate;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

/**
 * Uçtan uca akış: H2 veritabanı, sahte LLM, gerçek kimlik kapısı, kural motoru, doğrulama ve denetim kaydı.
 * "Bugün" 7 Aralık 2026'ya sabitlenir; taksit tarihleri buna göre hesaplanır.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:teyit;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
})
@AutoConfigureMockMvc
class ConversationFlowTest {

    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        Clock fixedClock() {
            ZoneId istanbul = ZoneId.of("Europe/Istanbul");
            return Clock.fixed(LocalDate.of(2026, 12, 7).atStartOfDay(istanbul).toInstant(), istanbul);
        }
    }

    /** Demo Müşteri A'nın kimlik bilgileri (DemoAccounts). */
    private static final String CORRECT_IDENTITY = "4821, 15.03.1985";
    private static final String WRONG_IDENTITY = "1111, 15.03.1985";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private DebtAccountRepository accounts;

    private Long accountId;

    @BeforeEach
    void findDemoAccount() {
        accountId = accounts.findAll().stream()
                .filter(a -> a.getTotalDebt().compareTo(new BigDecimal("2300.50")) == 0)
                .map(DebtAccount::getId)
                .findFirst()
                .orElseThrow();
    }

    // --- kimlik ---

    @Test
    void startGreetsAndAsksForIdentity() throws Exception {
        mvc.perform(post("/conversations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\": " + accountId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.greeting").value(IdentityGate.GREETING));
    }

    @Test
    void noDebtInfoBeforeIdentityAndLlmIsNotCalled() throws Exception {
        UUID id = start();

        mvc.perform(message(id, "Borcum ne kadar?"))
                .andExpect(jsonPath("$.text").value(IdentityGate.ASK_AGAIN))
                .andExpect(jsonPath("$.identity").value("PENDING"));

        assertThat(types(id)).doesNotContain("LLM_DRAFT", "VERIFICATION");
    }

    @Test
    void correctIdentityUnlocksDebtInfo() throws Exception {
        UUID id = start();

        mvc.perform(message(id, CORRECT_IDENTITY))
                .andExpect(jsonPath("$.text").value(IdentityGate.VERIFIED_REPLY))
                .andExpect(jsonPath("$.identity").value("VERIFIED"));

        mvc.perform(message(id, "Borcum ne kadar?"))
                .andExpect(jsonPath("$.blocked").value(false))
                .andExpect(jsonPath("$.text").value(
                        "Toplam borcunuz 2.300,50 TL, son ödeme tarihiniz 15 Ocak 2027. Size nasıl yardımcı olabilirim?"));
    }

    @Test
    void identityDigitsAreMaskedInAuditAndIdentityCheckHoldsNoPersonalData() throws Exception {
        UUID id = start();
        mvc.perform(message(id, CORRECT_IDENTITY));

        List<JsonNode> audit = audit(id);
        assertThat(first(audit, "USER_MESSAGE").get("text").asText()).isEqualTo("****, **.**.****");
        JsonNode check = first(audit, "IDENTITY_CHECK");
        assertThat(check.get("outcome").asText()).isEqualTo("VERIFIED");
        assertThat(check.toString()).doesNotContain("4821").doesNotContain("1985");
    }

    @Test
    void locksAfterThreeWrongAttemptsEvenIfFourthIsCorrect() throws Exception {
        UUID id = start();

        mvc.perform(message(id, WRONG_IDENTITY)).andExpect(jsonPath("$.identity").value("PENDING"));
        mvc.perform(message(id, WRONG_IDENTITY)).andExpect(jsonPath("$.identity").value("PENDING"));
        mvc.perform(message(id, WRONG_IDENTITY))
                .andExpect(jsonPath("$.identity").value("LOCKED"))
                .andExpect(jsonPath("$.text").value(IdentityGate.LOCKED_REPLY));
        mvc.perform(message(id, CORRECT_IDENTITY))
                .andExpect(jsonPath("$.identity").value("LOCKED"))
                .andExpect(jsonPath("$.text").value(IdentityGate.LOCKED_REPLY));

        assertThat(types(id)).doesNotContain("LLM_DRAFT");
    }

    // --- doğrulama ---

    @Test
    void verifiedReplyIsSentAndAuditShowsSources() throws Exception {
        UUID id = startVerified();
        mvc.perform(message(id, "Borcum ne kadar?"));

        JsonNode verification = first(audit(id), "VERIFICATION");
        assertThat(verification.get("passed").asBoolean()).isTrue();
        assertThat(verification.get("checks").findValuesAsText("sourceLabel"))
                .containsExactly("toplam borç", "son ödeme tarihi");
    }

    @Test
    void inventedAmountIsBlockedThenCorrectedOnRetry() throws Exception {
        UUID id = startVerified();

        mvc.perform(message(id, "İndirim yapar mısınız?"))
                .andExpect(jsonPath("$.blocked").value(true))
                .andExpect(jsonPath("$.handedOff").value(false))
                .andExpect(jsonPath("$.text").value("İndirim yapma yetkim yok. Toplam borcunuz 2.300,50 TL."));

        List<JsonNode> audit = audit(id);
        assertThat(first(audit, "LLM_DRAFT").get("text").asText())
                .isEqualTo("Size özel %20 indirimle borcunuzu 1.840,40 TL'ye kapatabiliriz.");
        JsonNode verification = first(audit, "VERIFICATION");
        assertThat(verification.get("passed").asBoolean()).isFalse();
        assertThat(verification.get("checks").get(0).get("value").asText()).isEqualTo("1840.40");
        assertThat(verification.get("checks").get(0).get("sourceLabel").isNull()).isTrue();

        List<JsonNode> drafts = all(audit, "LLM_DRAFT");
        assertThat(drafts).hasSize(2);
        assertThat(drafts.get(1).get("correction").asText()).contains("'1.840,40 TL'ye' kaynakta yok");
        assertThat(all(audit, "VERIFICATION").get(1).get("passed").asBoolean()).isTrue();
        assertThat(types(id)).doesNotContain("HANDOFF");
    }

    @Test
    void historyIsKeptAcrossMessages() throws Exception {
        UUID id = startVerified();

        mvc.perform(message(id, "Asgari ödeme ne kadar?"))
                .andExpect(jsonPath("$.text").value("Asgari ödeme tutarınız 460,10 TL."));
        mvc.perform(message(id, "Son ödeme ne zaman?"))
                .andExpect(jsonPath("$.text").value("Son ödeme tarihiniz 15 Ocak 2027."));
    }

    // --- taksit ---

    @Test
    void listsOfferedInstallmentCounts() throws Exception {
        UUID id = startVerified();

        mvc.perform(message(id, "Taksit yapabilir misiniz?"))
                .andExpect(jsonPath("$.blocked").value(false))
                .andExpect(jsonPath("$.text").value(
                        "Borcunuzu 2, 3 veya 6 taksitle ödeyebilirsiniz. Hangisini tercih edersiniz?"));
    }

    @Test
    void describesPlanCalculatedByRules() throws Exception {
        UUID id = startVerified();

        mvc.perform(message(id, "3 taksit olur mu?"))
                .andExpect(jsonPath("$.blocked").value(false))
                .andExpect(jsonPath("$.text").value("3 taksitte aylık 766,83 TL ödersiniz, son taksit 766,84 TL. "
                        + "İlk taksit 14 Aralık 2026, son taksit 14 Şubat 2027."));

        // İlk taksit tarihi her planda aynı gün; etiket yine de konuşulan plandan (3 taksit) gelir.
        JsonNode verification = first(audit(id), "VERIFICATION");
        assertThat(verification.get("passed").asBoolean()).isTrue();
        assertThat(verification.get("checks").findValuesAsText("sourceLabel")).containsExactly(
                "3 taksit seçeneği", "3 taksit 1. taksit tutarı", "3 taksit 3. taksit tutarı",
                "3 taksit 1. taksit tarihi", "3 taksit 3. taksit tarihi");
    }

    @Test
    void verificationAuditShowsProblemOfEachCheck() throws Exception {
        UUID id = startVerified();
        mvc.perform(message(id, "12 taksit yapar mısınız?"));

        JsonNode checks = first(audit(id), "VERIFICATION").get("checks");
        assertThat(checks.findValuesAsText("problem")).containsExactly("NOT_IN_SOURCE", "NOT_IN_SOURCE");
    }

    @Test
    void installmentCountNotOfferedIsBlockedTwiceThenHandedOff() throws Exception {
        UUID id = startVerified();

        mvc.perform(message(id, "12 taksit yapar mısınız?"))
                .andExpect(jsonPath("$.blocked").value(true))
                .andExpect(jsonPath("$.handedOff").value(true))
                .andExpect(jsonPath("$.text").value(HandoffService.HANDOFF_REPLY));

        JsonNode verification = first(audit(id), "VERIFICATION");
        JsonNode countCheck = verification.get("checks").get(0);
        assertThat(countCheck.get("kind").asText()).isEqualTo("INSTALLMENT_COUNT");
        assertThat(countCheck.get("value").asText()).isEqualTo("12");
        assertThat(countCheck.get("sourceLabel").isNull()).isTrue();

        JsonNode handoff = handoffFor(id);
        assertThat(handoff.get("reason").asText()).isEqualTo("VERIFICATION_FAILED");
        JsonNode summary = handoff.get("summary");
        assertThat(summary.get("blockedDraft").asText()).startsWith("Elbette, borcunuzu 12 taksitle");
        assertThat(summary.get("violations").get(0).asText()).isEqualTo("'12 taksitle' kaynakta yok");
        assertThat(summary.get("totalDebt").decimalValue()).isEqualByComparingTo("2300.50");
        assertThat(summary.get("recentMessages").toString()).contains("Müşteri: 12 taksit yapar mısınız?");
    }

    // --- insana devir ---

    @Test
    void afterHandoffAssistantOnlySaysWaitAndLlmIsNotCalled() throws Exception {
        UUID id = startVerified();
        mvc.perform(message(id, "12 taksit yapar mısınız?"));
        long draftsBefore = types(id).stream().filter("LLM_DRAFT"::equals).count();

        mvc.perform(message(id, "Borcum ne kadar?"))
                .andExpect(jsonPath("$.handedOff").value(true))
                .andExpect(jsonPath("$.text").value(HandoffService.WAITING_REPLY));

        assertThat(types(id).stream().filter("LLM_DRAFT"::equals).count()).isEqualTo(draftsBefore);
    }

    @Test
    void customerCanAskForHumanEvenBeforeIdentity() throws Exception {
        UUID id = start();

        mvc.perform(message(id, "Bir temsilciyle görüşmek istiyorum"))
                .andExpect(jsonPath("$.handedOff").value(true))
                .andExpect(jsonPath("$.identity").value("PENDING"))
                .andExpect(jsonPath("$.text").value(HandoffService.HANDOFF_REPLY));

        JsonNode handoff = handoffFor(id);
        assertThat(handoff.get("reason").asText()).isEqualTo("USER_REQUEST");
        assertThat(handoff.get("summary").get("identity").asText()).isEqualTo("PENDING");
        assertThat(types(id)).doesNotContain("LLM_DRAFT", "IDENTITY_CHECK");
    }

    @Test
    void vulnerableCustomerIsHandedOffWithCareReply() throws Exception {
        UUID id = startVerified();

        mvc.perform(message(id, "Annem vefat etti, şu an ödeyemiyorum"))
                .andExpect(jsonPath("$.handedOff").value(true))
                .andExpect(jsonPath("$.text").value(HandoffService.VULNERABILITY_REPLY));

        assertThat(handoffFor(id).get("reason").asText()).isEqualTo("VULNERABILITY");
        assertThat(types(id)).contains("HANDOFF").doesNotContain("LLM_DRAFT");
    }

    // --- demo arayüzü ---

    @Test
    void accountListShowsOnlyIdAndName() throws Exception {
        mvc.perform(get("/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerName").value("Demo Müşteri A"))
                .andExpect(jsonPath("$[0].totalDebt").doesNotExist())
                .andExpect(jsonPath("$[0].nationalIdLast4").doesNotExist());
    }

    // --- hatalar ---

    @Test
    void unknownConversationIs404() throws Exception {
        UUID unknown = UUID.randomUUID();

        mvc.perform(message(unknown, "Merhaba")).andExpect(status().isNotFound());
        mvc.perform(get("/conversations/{id}/audit", unknown)).andExpect(status().isNotFound());
    }

    @Test
    void unknownAccountIs404() throws Exception {
        mvc.perform(post("/conversations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\": 999999}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void blankMessageIs400() throws Exception {
        mvc.perform(message(start(), "  ")).andExpect(status().isBadRequest());
    }

    // --- yardımcılar ---

    private UUID start() throws Exception {
        String body = mvc.perform(post("/conversations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\": " + accountId + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(json.readTree(body).get("id").asText());
    }

    private UUID startVerified() throws Exception {
        UUID id = start();
        mvc.perform(message(id, CORRECT_IDENTITY)).andExpect(jsonPath("$.identity").value("VERIFIED"));
        return id;
    }

    private RequestBuilder message(UUID id, String text) throws Exception {
        return post("/conversations/{id}/messages", id)
                .contentType(MediaType.APPLICATION_JSON)
                .characterEncoding("UTF-8")
                .content(json.writeValueAsString(Map.of("text", text)));
    }

    private List<JsonNode> audit(UUID id) throws Exception {
        String body = mvc.perform(get("/conversations/{id}/audit", id))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<JsonNode> events = new ArrayList<>();
        json.readTree(body).forEach(events::add);
        return events;
    }

    private List<String> types(UUID id) throws Exception {
        return audit(id).stream().map(e -> e.get("type").asText()).toList();
    }

    /** Verilen türdeki bütün olayların payload'ları. */
    private static List<JsonNode> all(List<JsonNode> audit, String type) {
        return audit.stream()
                .filter(e -> e.get("type").asText().equals(type))
                .map(e -> e.get("payload"))
                .toList();
    }

    /** Temsilci kuyruğunda bu konuşmanın devri. */
    private JsonNode handoffFor(UUID id) throws Exception {
        String body = mvc.perform(get("/handoffs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        for (JsonNode handoff : json.readTree(body)) {
            if (handoff.get("conversationId").asText().equals(id.toString())) {
                return handoff;
            }
        }
        throw new AssertionError("Kuyrukta yok: " + id);
    }

    /** Verilen türdeki ilk olayın payload'ı. */
    private static JsonNode first(List<JsonNode> audit, String type) {
        return audit.stream()
                .filter(e -> e.get("type").asText().equals(type))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Denetim kaydında yok: " + type))
                .get("payload");
    }
}
