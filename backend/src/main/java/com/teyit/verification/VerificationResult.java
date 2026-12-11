package com.teyit.verification;

import java.util.List;

/**
 * Bir LLM cevabının doğrulama sonucu.
 *
 * @param checks cevaptaki her tutar ve tarih, cevaptaki sırasıyla
 */
public record VerificationResult(List<Check> checks) {

    public VerificationResult {
        checks = List.copyOf(checks);
    }

    /** Cevaptaki her rakam ve tarih kaynakta varsa true. Rakam içermeyen cevap da geçer. */
    public boolean passed() {
        return checks.stream().allMatch(Check::passed);
    }

    /** Kaynakta karşılığı olmayan ya da yanlış plana ait rakam ve tarihler. */
    public List<Check> violations() {
        return checks.stream().filter(c -> !c.passed()).toList();
    }
}
