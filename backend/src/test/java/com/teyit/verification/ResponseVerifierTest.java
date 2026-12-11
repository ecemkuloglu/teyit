package com.teyit.verification;

import static org.assertj.core.api.Assertions.assertThat;

import com.teyit.verification.Check.Kind;
import com.teyit.verification.turkish.TurkishAmountExtractor;
import com.teyit.verification.turkish.TurkishDateExtractor;
import com.teyit.verification.turkish.TurkishInstallmentCountExtractor;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class ResponseVerifierTest {

    private static final ZoneId ISTANBUL = ZoneId.of("Europe/Istanbul");
    private static final Clock CLOCK = Clock.fixed(
            LocalDate.of(2026, 12, 7).atStartOfDay(ISTANBUL).toInstant(), ISTANBUL);

    private final ResponseVerifier verifier = new ResponseVerifier(
            new TurkishAmountExtractor(), new TurkishDateExtractor(), new TurkishInstallmentCountExtractor(), CLOCK);

    private final SourceFacts facts = SourceFacts.builder()
            .amount("toplam borç", new BigDecimal("2300.50"))
            .amount("3 taksit aylık tutar", new BigDecimal("766.83"))
            .date("son ödeme tarihi", LocalDate.of(2027, 1, 15))
            .installmentCount("3 taksit seçeneği", 3)
            .build();

    @Test
    void passesWhenEveryAmountAndDateIsInSource() {
        VerificationResult result = verifier.verify(
                "Toplam borcunuz 2.300,50 TL ve son ödeme tarihiniz 15 Ocak 2027.", facts);

        assertThat(result.passed()).isTrue();
        assertThat(result.checks()).extracting(Check::kind, Check::text, Check::sourceLabel)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(Kind.AMOUNT, "2.300,50 TL", "toplam borç"),
                        org.assertj.core.groups.Tuple.tuple(Kind.DATE, "15 Ocak 2027", "son ödeme tarihi"));
    }

    @Test
    void acceptsWrittenOutAmountEqualToSource() {
        VerificationResult result = verifier.verify(
                "Borcunuz iki bin üç yüz lira elli kuruş.", facts);

        assertThat(result.passed()).isTrue();
    }

    @Test
    void ignoresScaleDifference() {
        SourceFacts whole = SourceFacts.builder().amount("borç", new BigDecimal("2300")).build();

        assertThat(verifier.verify("Borcunuz 2.300,00 TL.", whole).passed()).isTrue();
    }

    @Test
    void failsOnAmountNotInSource() {
        String reply = "Toplam borcunuz 2.350 TL, 15 Ocak 2027'ye kadar ödeyebilirsiniz.";

        VerificationResult result = verifier.verify(reply, facts);

        assertThat(result.passed()).isFalse();
        assertThat(result.violations()).singleElement().satisfies(v -> {
            assertThat(v.kind()).isEqualTo(Kind.AMOUNT);
            assertThat(v.value()).isEqualTo("2350.00");
            assertThat(v.sourceLabel()).isNull();
            assertThat(reply.substring(v.start(), v.end())).isEqualTo("2.350 TL");
        });
    }

    @Test
    void failsOnDateNotInSource() {
        VerificationResult result = verifier.verify("Son ödeme tarihiniz 15.02.2027.", facts);

        assertThat(result.passed()).isFalse();
        assertThat(result.violations()).singleElement()
                .satisfies(v -> {
                    assertThat(v.kind()).isEqualTo(Kind.DATE);
                    assertThat(v.value()).isEqualTo("2027-02-15");
                });
    }

    @Test
    void dateWithoutYearMatchesOnDayAndMonth() {
        VerificationResult result = verifier.verify("15 Ocak'a kadar ödemeniz gerekiyor.", facts);

        assertThat(result.passed()).isTrue();
        assertThat(result.checks()).singleElement()
                .satisfies(c -> assertThat(c.value()).isEqualTo("--01-15"));
    }

    @Test
    void dateWithoutYearStillFailsOnWrongDay() {
        assertThat(verifier.verify("16 Ocak'a kadar ödeyebilirsiniz.", facts).passed()).isFalse();
    }

    @Test
    void dateWithExplicitWrongYearFails() {
        assertThat(verifier.verify("Son tarih 15 Ocak 2028.", facts).passed()).isFalse();
    }

    @Test
    void reportsEveryViolation() {
        VerificationResult result = verifier.verify(
                "Borcunuz 2.300,50 TL. Aylık 800 TL, ilk ödeme 20 Ocak 2027.", facts);

        assertThat(result.checks()).hasSize(3);
        assertThat(result.violations()).extracting(Check::text)
                .containsExactly("800 TL", "20 Ocak 2027");
    }

    @Test
    void replyWithoutNumbersPassesWithNoChecks() {
        VerificationResult result = verifier.verify("Size nasıl yardımcı olabilirim?", facts);

        assertThat(result.passed()).isTrue();
        assertThat(result.checks()).isEmpty();
    }

    @Test
    void allowedInstallmentCountPasses() {
        VerificationResult result = verifier.verify("Borcunuzu 3 taksitte, ayda 766,83 TL ödeyebilirsiniz.", facts);

        assertThat(result.passed()).isTrue();
        assertThat(result.checks()).extracting(Check::kind).containsExactly(Kind.INSTALLMENT_COUNT, Kind.AMOUNT);
    }

    @Test
    void installmentCountNotOfferedFails() {
        VerificationResult result = verifier.verify("İsterseniz 12 taksit yapabiliriz.", facts);

        assertThat(result.violations()).singleElement().satisfies(v -> {
            assertThat(v.kind()).isEqualTo(Kind.INSTALLMENT_COUNT);
            assertThat(v.value()).isEqualTo("12");
        });
    }

    @Test
    void mergeCombinesSourcesAndRejectsDuplicateLabels() {
        SourceFacts other = SourceFacts.builder().installmentCount("6 taksit seçeneği", 6).build();

        assertThat(facts.merge(other).installmentCounts()).containsOnlyKeys("3 taksit seçeneği", "6 taksit seçeneği");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> facts.merge(facts))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
