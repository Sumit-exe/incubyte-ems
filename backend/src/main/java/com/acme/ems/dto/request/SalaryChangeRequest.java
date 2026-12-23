package com.acme.ems.dto.request;

import com.acme.ems.enums.SalaryReason;
import com.acme.ems.model.SalaryChange;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record SalaryChangeRequest(
        @NotNull(message = "Enter the salary.")
        @Digits(integer = 12, fraction = 2, message = "Enter an amount with at most two decimal places.")
        BigDecimal annualAmount,
        @NotBlank(message = "Choose a currency.") String currency,
        @NotNull(message = "Enter the date it takes effect.") LocalDate effectiveDate,
        @NotNull(message = "Choose a reason.") SalaryReason reason) {

    public SalaryChange toChange() {
        return new SalaryChange(annualAmount, currency, effectiveDate, reason);
    }
}
