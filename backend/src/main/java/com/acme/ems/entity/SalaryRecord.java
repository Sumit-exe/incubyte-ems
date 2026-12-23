package com.acme.ems.entity;

import com.acme.ems.enums.SalaryReason;
import com.acme.ems.model.SalaryChange;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/** One entry in an employee's salary history. Never updated once saved. */
@Table("salary_record")
public record SalaryRecord(
        @Id Long id, Long employeeId, BigDecimal annualAmount, String currency,
        LocalDate effectiveDate, SalaryReason reason, String createdBy, Instant createdAt) {

    public static SalaryRecord of(Long employeeId, SalaryChange change, String createdBy, Instant now) {
        return new SalaryRecord(null, employeeId, change.annualAmount(), change.currency(),
                change.effectiveDate(), change.reason(), createdBy, now);
    }

    /** Used by Spring Data to return the generated id. */
    public SalaryRecord withId(Long id) {
        return new SalaryRecord(
                id, employeeId, annualAmount, currency, effectiveDate, reason, createdBy, createdAt);
    }
}
