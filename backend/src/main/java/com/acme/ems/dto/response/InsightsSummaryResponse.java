package com.acme.ems.dto.response;

import com.acme.ems.model.PayFigures;
import com.acme.ems.model.PayFigures.Scope;
import com.acme.ems.model.PayrollPoint;
import com.acme.ems.model.YearActivity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Figures for the dashboard: active employees only, converted to US dollars at fixed rates.
 *
 * @param history payroll on the same day of each of the last twelve months, ending today
 */
public record InsightsSummaryResponse(
        Totals totals, LocalDate ratesAsOf, List<Group> byCountry, List<Group> byDepartment, List<Group> byLevel,
        List<PayrollPoint> history, YearActivity lastYear, List<RecentChangeResponse> recentChanges) {

    /** @param medianUsd null when nobody is employed */
    public record Totals(long employees, BigDecimal payrollUsd, BigDecimal medianUsd) {
    }

    public record Group(String name, long employees, BigDecimal payrollUsd,
                        BigDecimal minUsd, BigDecimal medianUsd, BigDecimal maxUsd) {
    }

    public static InsightsSummaryResponse from(
            List<PayFigures> figures, LocalDate ratesAsOf, List<PayrollPoint> history,
            YearActivity lastYear, List<RecentChangeResponse> recentChanges) {
        Totals totals = figures.stream()
                .filter(pay -> pay.scope() == Scope.ORGANIZATION)
                .map(pay -> new Totals(pay.employees(), pay.payrollUsd(), pay.medianUsd()))
                .findFirst()
                .orElseThrow();
        List<Group> byLevel = groups(figures, Scope.LEVEL).stream()
                .sorted(Comparator.comparing(Group::name))
                .toList();
        return new InsightsSummaryResponse(
                totals, ratesAsOf, groups(figures, Scope.COUNTRY), groups(figures, Scope.DEPARTMENT), byLevel,
                history, lastYear, recentChanges);
    }

    private static List<Group> groups(List<PayFigures> figures, Scope scope) {
        return figures.stream()
                .filter(pay -> pay.scope() == scope)
                .map(pay -> new Group(pay.name(), pay.employees(), pay.payrollUsd(),
                        pay.minUsd(), pay.medianUsd(), pay.maxUsd()))
                .toList();
    }
}
