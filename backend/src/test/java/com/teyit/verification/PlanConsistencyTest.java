package com.teyit.verification;

import static org.assertj.core.api.Assertions.assertThat;

import com.teyit.verification.Check.Problem;
import com.teyit.verification.turkish.TurkishAmountExtractor;
import com.teyit.verification.turkish.TurkishDateExtractor;
import com.teyit.verification.turkish.TurkishInstallmentCountExtractor;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

/** Bir cevapta konuşulan taksit planı ile o cevaptaki tutar ve tarihlerin aynı plandan gelmesi. */
class PlanConsistencyTest {

    private static final ZoneId ISTANBUL = ZoneId.of("Europe/Istanbul");
    private static final Clock CLOCK = Clock.fixed(
            LocalDate.of(2026, 12, 7).atStartOfDay(ISTANBUL).toInstant(), ISTANBUL);

    private final ResponseVerifier verifier = new ResponseVerifier(new TurkishAmountExtractor(),
            new TurkishDateExtractor(), new TurkishInstallmentCountExtractor(), CLOCK);

    /** 2.300,50 TL borç: 3 taksit 766,83 / 766,84, 6 taksit 383,41 / 383,45. İlk taksitler aynı gün. */
    private final SourceFacts facts = SourceFacts.builder()
            .amount("toplam borç", new BigDecimal("2300.50"))
            .installmentCount("3 taksit seçeneği", 3, "3")
            .amount("3/1 tutar", new BigDecimal("766.83"), "3")
            .amount("3/2 tutar", new BigDecimal("766.83"), "3")
            .amount("3/3 tutar", new BigDecimal("766.84"), "3")
            .date("3/1 tarih", LocalDate.of(2026, 12, 14), "3")
            .date("3/3 tarih", LocalDate.of(2027, 2, 14), "3")
            .installmentCount("6 taksit seçeneği", 6, "6")
            .amount("6/1 tutar", new BigDecimal("383.41"), "6")
            .amount("6/6 tutar", new BigDecimal("383.45"), "6")
            .date("6/1 tarih", LocalDate.of(2026, 12, 14), "6")
            .date("6/6 tarih", LocalDate.of(2027, 5, 14), "6")
            .build();

    @Test
    void amountsAndDatesFromMentionedPlanPass() {
        VerificationResult result = verifier.verify(
                "3 taksitte aylık 766,83 TL, son taksit 766,84 TL. İlk taksit 14 Aralık 2026, son taksit 14 Şubat 2027.",
                facts);

        assertThat(result.passed()).isTrue();
    }

    @Test
    void sharedDateIsLabelledWithMentionedPlan() {
        VerificationResult result = verifier.verify("6 taksitte ilk taksit 14 Aralık 2026.", facts);

        assertThat(result.checks()).extracting(Check::sourceLabel).containsExactly("6 taksit seçeneği", "6/1 tarih");
    }

    @Test
    void amountFromAnotherPlanIsMismatch() {
        VerificationResult result = verifier.verify("6 taksitte aylık 766,83 TL ödersiniz.", facts);

        assertThat(result.violations()).singleElement().satisfies(v -> {
            assertThat(v.problem()).isEqualTo(Problem.PLAN_MISMATCH);
            assertThat(v.text()).isEqualTo("766,83 TL");
            assertThat(v.sourceLabel()).isEqualTo("3/1 tutar");
        });
    }

    @Test
    void dateFromAnotherPlanIsMismatch() {
        VerificationResult result = verifier.verify("3 taksitte son taksit 14 Mayıs 2027.", facts);

        assertThat(result.violations()).singleElement()
                .satisfies(v -> assertThat(v.problem()).isEqualTo(Problem.PLAN_MISMATCH));
    }

    @Test
    void contextCarriesIntoNextSentence() {
        VerificationResult result = verifier.verify("6 taksit yapabiliriz. Aylık 766,83 TL.", facts);

        assertThat(result.violations()).singleElement()
                .satisfies(v -> assertThat(v.problem()).isEqualTo(Problem.PLAN_MISMATCH));
    }

    @Test
    void withoutCountAllPlanValuesMustComeFromOnePlan() {
        VerificationResult result = verifier.verify("Aylık 766,83 TL, son taksit 383,45 TL.", facts);

        assertThat(result.violations()).singleElement().satisfies(v -> {
            assertThat(v.text()).isEqualTo("383,45 TL");
            assertThat(v.problem()).isEqualTo(Problem.PLAN_MISMATCH);
        });
    }

    @Test
    void withoutCountSinglePlanPasses() {
        assertThat(verifier.verify("Aylık 766,83 TL, son taksit 766,84 TL.", facts).passed()).isTrue();
    }

    @Test
    void comparingPlansSwitchesContext() {
        VerificationResult result = verifier.verify(
                "3 taksitte aylık 766,83 TL, 6 taksitte aylık 383,41 TL ödersiniz.", facts);

        assertThat(result.passed()).isTrue();
    }

    @Test
    void listedCountsAllowAnyOfThem() {
        VerificationResult result = verifier.verify(
                "3 veya 6 taksit yapabiliriz, ilk taksit 14 Aralık 2026.", facts);

        assertThat(result.passed()).isTrue();
    }

    @Test
    void accountLevelAmountIsFineInsidePlanContext() {
        VerificationResult result = verifier.verify(
                "Toplam 2.300,50 TL borcunuzu 6 taksitte, aylık 383,41 TL ödeyebilirsiniz.", facts);

        assertThat(result.passed()).isTrue();
    }

    @Test
    void unknownValueIsNotInSourceNotMismatch() {
        VerificationResult result = verifier.verify("3 taksitte aylık 700 TL.", facts);

        assertThat(result.violations()).singleElement().satisfies(v -> {
            assertThat(v.problem()).isEqualTo(Problem.NOT_IN_SOURCE);
            assertThat(v.sourceLabel()).isNull();
        });
    }
}
