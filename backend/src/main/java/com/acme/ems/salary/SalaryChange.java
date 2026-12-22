package com.acme.ems.salary;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A requested salary entry, not yet checked or saved. */
public record SalaryChange(
        BigDecimal annualAmount, String currency, LocalDate effectiveDate, SalaryReason reason) {
}
