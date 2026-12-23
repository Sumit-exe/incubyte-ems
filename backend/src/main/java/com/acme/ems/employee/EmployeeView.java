package com.acme.ems.employee;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * An employee with their pay today. Pay is null before a future starting date.
 */
record EmployeeView(
        Long id,
        String employeeCode,
        String fullName,
        String email,
        String countryCode,
        String department,
        String jobTitle,
        String level,
        LocalDate hireDate,
        LocalDate terminationDate,
        boolean active,
        BigDecimal annualAmount,
        String currency) {
}
