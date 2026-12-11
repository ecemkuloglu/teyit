package com.teyit.account;

import com.teyit.verification.SourceFacts;

/** Borç kaydından, müşteriye söylenmesine izin verilen rakam ve tarihleri çıkarır. */
public final class AccountFacts {

    public static final String TOTAL_DEBT = "toplam borç";
    public static final String MINIMUM_PAYMENT = "asgari ödeme";
    public static final String DUE_DATE = "son ödeme tarihi";

    private AccountFacts() {
    }

    public static SourceFacts of(DebtAccount account) {
        return SourceFacts.builder()
                .amount(TOTAL_DEBT, account.getTotalDebt())
                .amount(MINIMUM_PAYMENT, account.getMinimumPayment())
                .date(DUE_DATE, account.getDueDate())
                .build();
    }
}
