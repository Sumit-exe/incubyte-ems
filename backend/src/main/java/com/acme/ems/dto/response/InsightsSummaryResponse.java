package com.acme.ems.dto.response;

import com.acme.ems.model.PayFigures;
import com.acme.ems.model.PayFigures.Scope;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Figures for the dashboard: active employees only, converted to US dollars at fixed rates. */
public record InsightsSummaryResponse(
        Totals totals, LocalDate ratesAsOf, List<Group> byCountry, List<Group> byDepartment,
        List<RecentChangeResponse> recentChanges) {

    /** @param medianUsd null when nobody is employed */
    public record Totals(long employees, BigDecimal payrollUsd, BigDecimal medianUsd) {
    }

    public record Group(String name, long employees, BigDecimal payrollUsd, BigDecimal medianUsd) {
    }

    public static InsightsSummaryResponse from(
            List<PayFigures> figures, LocalDate ratesAsOf, List<RecentChangeResponse> recentChanges) {
        Totals totals = figures.stream()
                .filter(pay -> pay.scope() == Scope.ORGANIZATION)
                .map(pay -> new Totals(pay.employees(), pay.payrollUsd(), pay.medianUsd()))
                .findFirst()
                .orElseThrow();
        return new InsightsSummaryResponse(
                totals, ratesAsOf, groups(figures, Scope.COUNTRY), groups(figures, Scope.DEPARTMENT), recentChanges);
    }

    private static List<Group> groups(List<PayFigures> figures, Scope scope) {
        return figures.stream()
                .filter(pay -> pay.scope() == scope)
                .map(pay -> new Group(pay.name(), pay.employees(), pay.payrollUsd(), pay.medianUsd()))
                .toList();
    }
}
