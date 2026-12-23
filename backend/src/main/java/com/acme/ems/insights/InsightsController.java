package com.acme.ems.insights;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Figures for the dashboard: active employees only, converted to US dollars at fixed rates. */
@RestController
class InsightsController {

    private static final int RECENT_CHANGES = 6;

    private static final String CURRENT_PAY = """
            WITH current_pay AS (
                SELECT DISTINCT ON (s.employee_id)
                       e.country_code, e.department, s.annual_amount * r.rate_to_usd AS usd
                FROM salary_record s
                JOIN employee e ON e.id = s.employee_id
                JOIN exchange_rate r ON r.currency = s.currency
                WHERE s.effective_date <= :today
                  AND (e.termination_date IS NULL OR e.termination_date >= :today)
                ORDER BY s.employee_id, s.effective_date DESC, s.id DESC
            )
            """;

    record Totals(long employees, BigDecimal payrollUsd, BigDecimal medianUsd) {
    }

    record Group(String name, long employees, BigDecimal payrollUsd, BigDecimal medianUsd) {
    }

    record RecentChange(
            Long employeeId, String fullName, String reason,
            BigDecimal annualAmount, String currency, LocalDate effectiveDate) {
    }

    record Summary(
            Totals totals, LocalDate ratesAsOf, List<Group> byCountry, List<Group> byDepartment,
            List<RecentChange> recentChanges) {
    }

    private final JdbcClient jdbc;
    private final Clock clock;

    InsightsController(JdbcClient jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @GetMapping("/api/insights/summary")
    Summary summary() {
        LocalDate today = LocalDate.now(clock);
        return new Summary(
                totals(today),
                jdbc.sql("SELECT max(as_of) FROM exchange_rate").query(LocalDate.class).single(),
                groupBy("country_code", today),
                groupBy("department", today),
                recentChanges());
    }

    private Totals totals(LocalDate today) {
        return jdbc.sql(CURRENT_PAY + """
                        SELECT count(*) AS employees,
                               coalesce(round(sum(usd), 2), 0) AS payroll_usd,
                               round(percentile_cont(0.5) WITHIN GROUP (ORDER BY usd)::numeric, 2) AS median_usd
                        FROM current_pay
                        """)
                .param("today", today)
                .query(Totals.class)
                .single();
    }

    /** @param column one of this class's own constants, never request input */
    private List<Group> groupBy(String column, LocalDate today) {
        return jdbc.sql(CURRENT_PAY + """
                        SELECT %1$s AS name, count(*) AS employees, round(sum(usd), 2) AS payroll_usd,
                               round(percentile_cont(0.5) WITHIN GROUP (ORDER BY usd)::numeric, 2) AS median_usd
                        FROM current_pay
                        GROUP BY %1$s
                        ORDER BY payroll_usd DESC, name
                        """.formatted(column))
                .param("today", today)
                .query(Group.class)
                .list();
    }

    private List<RecentChange> recentChanges() {
        return jdbc.sql("""
                        SELECT s.employee_id, e.full_name, s.reason, s.annual_amount, s.currency, s.effective_date
                        FROM salary_record s
                        JOIN employee e ON e.id = s.employee_id
                        ORDER BY s.id DESC
                        LIMIT :limit
                        """)
                .param("limit", RECENT_CHANGES)
                .query(RecentChange.class)
                .list();
    }
}
