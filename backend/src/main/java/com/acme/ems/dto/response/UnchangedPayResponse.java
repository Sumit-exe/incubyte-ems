package com.acme.ems.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Someone whose pay has stayed the same for a long time. */
public record UnchangedPayResponse(
        Long employeeId, String employeeCode, String fullName, String countryCode, String department,
        String jobTitle, String level, BigDecimal annualAmount, String currency, LocalDate unchangedSince) {
}
