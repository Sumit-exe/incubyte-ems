package com.acme.ems.salary;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

/** One entry in an employee's salary history. Never updated once saved. */
@Entity
@Immutable
public class SalaryRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long employeeId;
    private BigDecimal annualAmount;
    private String currency;
    private LocalDate effectiveDate;

    @Enumerated(EnumType.STRING)
    private SalaryReason reason;

    private String createdBy;

    @CreationTimestamp
    private Instant createdAt;

    protected SalaryRecord() {
        // for JPA
    }

    public SalaryRecord(Long employeeId, SalaryChange change, String createdBy) {
        this.employeeId = employeeId;
        this.annualAmount = change.annualAmount();
        this.currency = change.currency();
        this.effectiveDate = change.effectiveDate();
        this.reason = change.reason();
        this.createdBy = createdBy;
    }

    public Long getId() {
        return id;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public BigDecimal getAnnualAmount() {
        return annualAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public LocalDate getEffectiveDate() {
        return effectiveDate;
    }

    public SalaryReason getReason() {
        return reason;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
