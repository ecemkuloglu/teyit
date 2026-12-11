package com.teyit.rules;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Bir taksit: sırası, tutarı ve ödeme tarihi. */
public record Installment(int number, BigDecimal amount, LocalDate dueDate) {
}
