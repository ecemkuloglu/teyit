package com.teyit.llm;

import com.teyit.verification.SourceFacts;
import java.util.List;

/**
 * LLM'e giden istek.
 *
 * @param systemPrompt ajanın rolü ve kuralları, kullanabileceği rakamlar dahil
 * @param history      konuşma geçmişi, son mesaj müşterinin mesajı
 * @param facts        kullanılmasına izin verilen rakam ve tarihler
 * @param correction   önceki taslak doğrulamadan geçmediyse neyin yanlış olduğu; ilk denemede null
 */
public record LlmRequest(String systemPrompt, List<LlmMessage> history, SourceFacts facts, String correction) {

    public LlmRequest {
        history = List.copyOf(history);
    }

    public LlmRequest withCorrection(String correction) {
        return new LlmRequest(systemPrompt, history, facts, correction);
    }

    public String lastUserMessage() {
        for (int i = history.size() - 1; i >= 0; i--) {
            if (history.get(i).role() == LlmMessage.Role.USER) {
                return history.get(i).text();
            }
        }
        return "";
    }
}
