package com.acme.ems.dto.response;

import com.acme.ems.enums.SalaryReason;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RecentChangeResponse(
        Long employeeId, String fullName, SalaryReason reason,
        BigDecimal annualAmount, String currency, LocalDate effectiveDate) {
}
