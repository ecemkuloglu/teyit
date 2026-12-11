package com.teyit.identity;

import com.teyit.account.DebtAccount;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.stereotype.Service;

/**
 * Kimlik kapısı: müşteri, borç kaydındaki TC son 4 hane ve doğum tarihiyle eşleşene kadar
 * konuşma bu kapıda kalır. Cevaplar sabit metinlerdir; LLM'e gidilmez.
 *
 * <p>Sadece iki bilgiyi de veren ama yanlış veren deneme hatalı sayılır. Üçüncü hatada
 * konuşma kilitlenir.
 */
@Service
public class IdentityGate {

    public static final int MAX_FAILED_ATTEMPTS = 3;

    public static final String GREETING = "Merhaba, ben bankanın yapay zekâ asistanıyım. "
            + "Borcunuzla ilgili bilgi verebilmem için önce kimliğinizi doğrulamam gerekiyor. "
            + "Lütfen TC kimlik numaranızın son 4 hanesini ve doğum tarihinizi yazın (örnek: 1234, 15.03.1985).";

    public static final String ASK_AGAIN = "Kimliğinizi doğrulamak için TC kimlik numaranızın son 4 hanesine "
            + "ve doğum tarihinize ihtiyacım var (örnek: 1234, 15.03.1985).";

    public static final String VERIFIED_REPLY = "Teşekkürler, kimliğiniz doğrulandı. Size nasıl yardımcı olabilirim?";

    public static final String LOCKED_REPLY = "Kimliğinizi doğrulayamadığım için güvenliğiniz gereği bu görüşmede "
            + "borç bilgisi paylaşamıyorum. Lütfen müşteri hizmetlerimizle iletişime geçin.";

    public enum Outcome {
        VERIFIED,
        /** Mesajda iki bilgiden biri ya da ikisi yok; hatalı deneme sayılmaz. */
        INCOMPLETE,
        MISMATCH,
        LOCKED
    }

    /**
     * Bir deneme sonucu.
     *
     * @param failedAttempts bu denemeden sonraki toplam hatalı deneme sayısı
     * @param reply          müşteriye gidecek sabit cevap
     */
    public record Attempt(Outcome outcome, IdentityStatus status, int failedAttempts, String reply) {
    }

    private final IdentityClaimParser parser;

    public IdentityGate(IdentityClaimParser parser) {
        this.parser = parser;
    }

    public Attempt attempt(DebtAccount account, String text, int failedSoFar) {
        IdentityClaim claim = parser.parse(text);
        if (!claim.complete()) {
            return new Attempt(Outcome.INCOMPLETE, IdentityStatus.PENDING, failedSoFar, ASK_AGAIN);
        }

        boolean matches = sameSecret(claim.nationalIdLast4(), account.getNationalIdLast4())
                & claim.birthDate().equals(account.getBirthDate());
        if (matches) {
            return new Attempt(Outcome.VERIFIED, IdentityStatus.VERIFIED, failedSoFar, VERIFIED_REPLY);
        }

        int failed = failedSoFar + 1;
        if (failed >= MAX_FAILED_ATTEMPTS) {
            return new Attempt(Outcome.LOCKED, IdentityStatus.LOCKED, failed, LOCKED_REPLY);
        }
        int left = MAX_FAILED_ATTEMPTS - failed;
        return new Attempt(Outcome.MISMATCH, IdentityStatus.PENDING, failed,
                "Bilgiler kayıtlarımızla eşleşmedi. Lütfen tekrar deneyin, " + left + " deneme hakkınız kaldı.");
    }

    /** Kimlik aşamasındaki mesajları saklamadan önce rakamları gizler. */
    public static String mask(String text) {
        return text.replaceAll("\\d", "*");
    }

    private static boolean sameSecret(String given, String expected) {
        return MessageDigest.isEqual(given.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8));
    }
}
