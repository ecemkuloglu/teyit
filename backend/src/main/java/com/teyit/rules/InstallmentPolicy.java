package com.teyit.rules;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Bankanın taksit politikası; application.yml'de {@code teyit.rules} altında ayarlanır.
 *
 * @param installmentCounts    sunulabilecek taksit sayıları
 * @param minInstallmentAmount bir taksitin en az tutarı; bunun altına düşen planlar sunulmaz
 * @param firstPaymentInDays   ilk taksitin bugünden kaç gün sonra olacağı; sonrakiler aylık
 */
@ConfigurationProperties("teyit.rules")
public record InstallmentPolicy(List<Integer> installmentCounts, BigDecimal minInstallmentAmount,
        int firstPaymentInDays) {

    public InstallmentPolicy {
        installmentCounts = List.copyOf(installmentCounts);
    }
}
