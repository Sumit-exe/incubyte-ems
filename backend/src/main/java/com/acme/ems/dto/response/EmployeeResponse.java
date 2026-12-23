package com.acme.ems.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

/** An employee with their pay today. Pay is null before a future starting date. */
public record EmployeeResponse(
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
