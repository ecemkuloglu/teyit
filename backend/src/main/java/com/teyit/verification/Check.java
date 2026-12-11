package com.teyit.verification;

/**
 * Cevapta bulunan bir rakam, tarih ya da taksit sayısının kontrol sonucu. Denetim kaydına bu haliyle yazılabilir.
 *
 * @param kind        tutar, tarih ya da taksit sayısı
 * @param text        cevapta geçtiği hali, örn. "2.300,50 TL"
 * @param start       cevaptaki başlangıç konumu
 * @param end         cevaptaki bitiş konumu (hariç)
 * @param value       okunan değer: "2300.50", "2027-01-15", "3"; yılsız tarihte "--01-15"
 * @param sourceLabel eşleştiği kaynak verinin etiketi; kaynakta yoksa null
 * @param problem     sorun yoksa null
 */
public record Check(Kind kind, String text, int start, int end, String value, String sourceLabel, Problem problem) {

    public enum Kind {
        AMOUNT,
        DATE,
        INSTALLMENT_COUNT
    }

    public enum Problem {
        /** Değer kaynakta yok. */
        NOT_IN_SOURCE,
        /** Değer kaynakta var ama cevapta konuşulan taksit planına ait değil. */
        PLAN_MISMATCH
    }

    public boolean passed() {
        return problem == null;
    }
}
