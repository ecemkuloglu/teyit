package com.teyit.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Bir müşterinin tahsilattaki borç kaydı. */
@Entity
public class DebtAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String customerName;

    /** TC kimlik numarasının sadece son 4 hanesi; tam numara saklanmaz. */
    @Column(nullable = false, length = 4)
    private String nationalIdLast4;

    @Column(nullable = false)
    private LocalDate birthDate;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal totalDebt;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal minimumPayment;

    @Column(nullable = false)
    private LocalDate dueDate;

    protected DebtAccount() {
    }

    public DebtAccount(String customerName, String nationalIdLast4, LocalDate birthDate,
            BigDecimal totalDebt, BigDecimal minimumPayment, LocalDate dueDate) {
        this.customerName = customerName;
        this.nationalIdLast4 = nationalIdLast4;
        this.birthDate = birthDate;
        this.totalDebt = totalDebt;
        this.minimumPayment = minimumPayment;
        this.dueDate = dueDate;
    }

    public Long getId() {
        return id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getNationalIdLast4() {
        return nationalIdLast4;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public BigDecimal getTotalDebt() {
        return totalDebt;
    }

    public BigDecimal getMinimumPayment() {
        return minimumPayment;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }
}
