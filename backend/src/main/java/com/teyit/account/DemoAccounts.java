package com.teyit.account;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Veritabanı boşsa demo borç kayıtlarını ekler. İsimler ve tutarlar uydurmadır. */
@Component
class DemoAccounts implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoAccounts.class);

    private final DebtAccountRepository accounts;

    DemoAccounts(DebtAccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (accounts.count() > 0) {
            return;
        }
        List<DebtAccount> saved = accounts.saveAll(List.of(
                new DebtAccount("Demo Müşteri A", "4821", LocalDate.of(1985, 3, 15),
                        new BigDecimal("2300.50"), new BigDecimal("460.10"),
                        LocalDate.of(2027, 1, 15)),
                new DebtAccount("Demo Müşteri B", "7390", LocalDate.of(1990, 11, 2),
                        new BigDecimal("18750.00"), new BigDecimal("3750.00"),
                        LocalDate.of(2026, 12, 20))));
        saved.forEach(a -> log.info("Demo borç kaydı eklendi: id={} borç={}", a.getId(), a.getTotalDebt()));
    }
}
