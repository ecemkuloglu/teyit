package com.teyit.rules;

import com.teyit.account.DebtAccount;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Taksit planlarını hesaplar. Hesap burada yapılır, LLM'de değil: LLM sadece buradan çıkan
 * planları söyleyebilir.
 *
 * <p>Borç taksit sayısına bölünür, kuruş aşağı yuvarlanır, kalan kuruşlar son taksite eklenir.
 * Böylece toplam her zaman borca eşittir (2.300,50 / 3 = 766,83 + 766,83 + 766,84).
 * Faiz ve masraf yoktur.
 */
@Service
public class InstallmentPlanner {

    private final InstallmentPolicy policy;
    private final Clock clock;

    public InstallmentPlanner(InstallmentPolicy policy, Clock clock) {
        this.policy = policy;
        this.clock = clock;
    }

    public List<InstallmentPlan> plansFor(DebtAccount account) {
        return plansFor(account.getTotalDebt(), LocalDate.now(clock));
    }

    List<InstallmentPlan> plansFor(BigDecimal total, LocalDate today) {
        List<InstallmentPlan> plans = new ArrayList<>();
        if (total.signum() <= 0) {
            return plans;
        }
        LocalDate firstDue = today.plusDays(policy.firstPaymentInDays());

        for (int count : policy.installmentCounts()) {
            BigDecimal regular = total.divide(BigDecimal.valueOf(count), 2, RoundingMode.DOWN);
            if (regular.compareTo(policy.minInstallmentAmount()) < 0) {
                continue;
            }
            BigDecimal last = total.subtract(regular.multiply(BigDecimal.valueOf(count - 1)));

            List<Installment> installments = new ArrayList<>();
            for (int i = 1; i <= count; i++) {
                installments.add(new Installment(i, i == count ? last : regular, firstDue.plusMonths(i - 1)));
            }
            plans.add(new InstallmentPlan(count, installments));
        }
        return plans;
    }
}
