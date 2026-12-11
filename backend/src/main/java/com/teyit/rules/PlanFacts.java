package com.teyit.rules;

import com.teyit.verification.SourceFacts;
import java.util.List;

/**
 * Taksit planlarını doğrulayıcının izin listesine çevirir: her taksit sayısı, tutarı ve tarihi.
 * Bir planın değerleri aynı gruptadır; doğrulayıcı planları karıştıran cevapları bununla yakalar.
 */
public final class PlanFacts {

    private PlanFacts() {
    }

    public static SourceFacts of(List<InstallmentPlan> plans) {
        SourceFacts.Builder facts = SourceFacts.builder();
        for (InstallmentPlan plan : plans) {
            String group = groupName(plan.count());
            facts.installmentCount(countLabel(plan.count()), plan.count(), group);
            for (Installment installment : plan.installments()) {
                facts.amount(amountLabel(plan.count(), installment.number()), installment.amount(), group);
                facts.date(dateLabel(plan.count(), installment.number()), installment.dueDate(), group);
            }
        }
        return facts.build();
    }

    public static String groupName(int count) {
        return count + " taksit planı";
    }

    public static String countLabel(int count) {
        return count + " taksit seçeneği";
    }

    public static String amountLabel(int count, int number) {
        return count + " taksit " + number + ". taksit tutarı";
    }

    public static String dateLabel(int count, int number) {
        return count + " taksit " + number + ". taksit tarihi";
    }
}
