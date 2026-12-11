package com.teyit.rules;

import java.util.List;

/** Bir taksit planı. Taksitlerin toplamı her zaman borca eşittir. */
public record InstallmentPlan(int count, List<Installment> installments) {

    public InstallmentPlan {
        installments = List.copyOf(installments);
    }

    public Installment first() {
        return installments.get(0);
    }

    public Installment last() {
        return installments.get(installments.size() - 1);
    }
}
