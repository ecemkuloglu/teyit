package com.teyit.handoff;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Temsilcinin göreceği konuşma özeti. LLM'e yazdırılmaz, kayıtlardan kurulur: özet de uydurma içermemeli.
 *
 * @param reason          devir nedeni
 * @param identity        kimlik durumu (PENDING, VERIFIED, LOCKED)
 * @param accountId       borç kaydı
 * @param totalDebt       toplam borç
 * @param dueDate         son ödeme tarihi
 * @param recentMessages  son mesajlar, "Müşteri: ..." / "Asistan: ..." biçiminde
 * @param blockedDraft    doğrulamadan geçemeyen son LLM taslağı; yoksa null
 * @param violations      o taslaktaki sorunlu değerler; yoksa boş
 */
public record HandoffSummary(HandoffReason reason, String identity, Long accountId, BigDecimal totalDebt,
        LocalDate dueDate, List<String> recentMessages, String blockedDraft, List<String> violations) {

    public HandoffSummary {
        recentMessages = List.copyOf(recentMessages);
        violations = List.copyOf(violations);
    }
}
