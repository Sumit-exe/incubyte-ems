package com.acme.ems.dto.response;

import com.acme.ems.entity.SalaryRecord;
import com.acme.ems.enums.SalaryReason;
import com.acme.ems.enums.SalaryState;
import com.acme.ems.model.SalaryHistory;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record SalaryResponse(
        Long id, BigDecimal annualAmount, String currency, LocalDate effectiveDate,
        SalaryReason reason, SalaryState state, String createdBy, Instant createdAt) {

    /** The whole history, newest first. */
    public static List<SalaryResponse> listFrom(SalaryHistory history, LocalDate today) {
        return history.newestFirst().stream().map(entry -> from(entry, history.stateOf(entry, today))).toList();
    }

    private static SalaryResponse from(SalaryRecord entry, SalaryState state) {
        return new SalaryResponse(entry.id(), entry.annualAmount(), entry.currency(), entry.effectiveDate(),
                entry.reason(), state, entry.createdBy(), entry.createdAt());
    }
}
