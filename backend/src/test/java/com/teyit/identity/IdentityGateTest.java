package com.teyit.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.teyit.account.DebtAccount;
import com.teyit.identity.IdentityGate.Outcome;
import com.teyit.verification.turkish.TurkishDateExtractor;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class IdentityGateTest {

    private static final ZoneId ISTANBUL = ZoneId.of("Europe/Istanbul");
    private static final Clock CLOCK = Clock.fixed(
            LocalDate.of(2026, 12, 7).atStartOfDay(ISTANBUL).toInstant(), ISTANBUL);

    private final IdentityGate gate = new IdentityGate(new IdentityClaimParser(new TurkishDateExtractor(), CLOCK));

    private final DebtAccount account = new DebtAccount("Demo", "4821", LocalDate.of(1985, 3, 15),
            new BigDecimal("2300.50"), new BigDecimal("460.10"), LocalDate.of(2027, 1, 15));

    @Test
    void verifiesWhenBothMatch() {
        IdentityGate.Attempt attempt = gate.attempt(account, "4821, 15.03.1985", 0);

        assertThat(attempt.outcome()).isEqualTo(Outcome.VERIFIED);
        assertThat(attempt.status()).isEqualTo(IdentityStatus.VERIFIED);
        assertThat(attempt.failedAttempts()).isZero();
    }

    @Test
    void incompleteClaimDoesNotCountAsFailure() {
        IdentityGate.Attempt attempt = gate.attempt(account, "borcum ne kadar?", 2);

        assertThat(attempt.outcome()).isEqualTo(Outcome.INCOMPLETE);
        assertThat(attempt.status()).isEqualTo(IdentityStatus.PENDING);
        assertThat(attempt.failedAttempts()).isEqualTo(2);
        assertThat(attempt.reply()).isEqualTo(IdentityGate.ASK_AGAIN);
    }

    @Test
    void wrongLastFourCountsAsFailure() {
        IdentityGate.Attempt attempt = gate.attempt(account, "1111, 15.03.1985", 0);

        assertThat(attempt.outcome()).isEqualTo(Outcome.MISMATCH);
        assertThat(attempt.status()).isEqualTo(IdentityStatus.PENDING);
        assertThat(attempt.failedAttempts()).isEqualTo(1);
        assertThat(attempt.reply()).contains("2 deneme hakkınız");
    }

    @Test
    void wrongBirthDateCountsAsFailure() {
        assertThat(gate.attempt(account, "4821, 16.03.1985", 0).outcome()).isEqualTo(Outcome.MISMATCH);
    }

    @Test
    void locksAfterThirdFailure() {
        IdentityGate.Attempt attempt = gate.attempt(account, "1111, 15.03.1985", 2);

        assertThat(attempt.outcome()).isEqualTo(Outcome.LOCKED);
        assertThat(attempt.status()).isEqualTo(IdentityStatus.LOCKED);
        assertThat(attempt.failedAttempts()).isEqualTo(3);
        assertThat(attempt.reply()).isEqualTo(IdentityGate.LOCKED_REPLY);
    }

    @Test
    void masksDigits() {
        assertThat(IdentityGate.mask("4821, 15 Mart 1985")).isEqualTo("****, ** Mart ****");
    }
}
