package com.teyit.rules;

import static org.assertj.core.api.Assertions.assertThat;

import com.teyit.verification.SourceFacts;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class InstallmentPlannerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

    private final InstallmentPolicy policy = new InstallmentPolicy(List.of(2, 3, 6), new BigDecimal("250.00"), 7);
    private final InstallmentPlanner planner = new InstallmentPlanner(policy, java.time.Clock.systemUTC());

    @Test
    void splitsEvenlyAndPutsRemainderOnLastInstallment() {
        InstallmentPlan plan = plan(new BigDecimal("2300.50"), 3);

        assertThat(plan.installments()).extracting(Installment::amount)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("766.83"), new BigDecimal("766.83"), new BigDecimal("766.84"));
    }

    @Test
    void installmentsAlwaysSumToTotal() {
        BigDecimal total = new BigDecimal("2300.50");
        for (InstallmentPlan plan : planner.plansFor(total, TODAY)) {
            BigDecimal sum = plan.installments().stream().map(Installment::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
            assertThat(sum).as("%d taksit", plan.count()).isEqualByComparingTo(total);
        }
    }

    @Test
    void firstPaymentAfterConfiguredDaysThenMonthly() {
        InstallmentPlan plan = plan(new BigDecimal("2300.50"), 3);

        assertThat(plan.installments()).extracting(Installment::dueDate).containsExactly(
                LocalDate.of(2026, 12, 14), LocalDate.of(2027, 1, 14), LocalDate.of(2027, 2, 14));
    }

    @Test
    void dropsPlansBelowMinimumInstallment() {
        List<InstallmentPlan> plans = planner.plansFor(new BigDecimal("1000.00"), TODAY);

        // 6 taksit 166,66 TL olur; 250 TL'nin altında
        assertThat(plans).extracting(InstallmentPlan::count).containsExactly(2, 3);
    }

    @Test
    void noPlansForSmallOrZeroDebt() {
        assertThat(planner.plansFor(new BigDecimal("400.00"), TODAY)).isEmpty();
        assertThat(planner.plansFor(BigDecimal.ZERO, TODAY)).isEmpty();
    }

    @Test
    void factsListEveryCountAmountAndDate() {
        SourceFacts facts = PlanFacts.of(List.of(plan(new BigDecimal("2300.50"), 3)));

        assertThat(facts.installmentCounts()).containsEntry("3 taksit seçeneği", 3);
        assertThat(facts.amounts()).containsEntry("3 taksit 1. taksit tutarı", new BigDecimal("766.83"))
                .containsEntry("3 taksit 3. taksit tutarı", new BigDecimal("766.84"));
        assertThat(facts.dates()).containsEntry("3 taksit 3. taksit tarihi", LocalDate.of(2027, 2, 14));
        assertThat(facts.groupOf("3 taksit 3. taksit tutarı")).isEqualTo("3 taksit planı");
        assertThat(facts.groupOf("3 taksit seçeneği")).isEqualTo("3 taksit planı");
    }

    private InstallmentPlan plan(BigDecimal total, int count) {
        return planner.plansFor(total, TODAY).stream()
                .filter(p -> p.count() == count)
                .findFirst()
                .orElseThrow();
    }
}
