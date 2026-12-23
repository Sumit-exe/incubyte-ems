package com.acme.ems.repository;

import com.acme.ems.dto.response.RecentChangeResponse;
import com.acme.ems.model.PayFigures;
import java.time.LocalDate;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public class InsightsRepository {

    /** Finds everyone's current pay once, then adds it up three ways: in all, by country, by department. */
    private static final String PAY_FIGURES = """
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
            SELECT CASE
                       WHEN GROUPING(country_code) = 0 THEN 'COUNTRY'
                       WHEN GROUPING(department) = 0 THEN 'DEPARTMENT'
                       ELSE 'ORGANIZATION'
                   END AS scope,
                   coalesce(country_code, department) AS name,
                   count(*) AS employees,
                   coalesce(round(sum(usd), 2), 0) AS payroll_usd,
                   round(percentile_cont(0.5) WITHIN GROUP (ORDER BY usd)::numeric, 2) AS median_usd
            FROM current_pay
            GROUP BY GROUPING SETS ((), (country_code), (department))
            ORDER BY payroll_usd DESC, name
            """;

    private static final String RECENT_CHANGES = """
            SELECT s.employee_id, e.full_name, s.reason, s.annual_amount, s.currency, s.effective_date
            FROM salary_record s
            JOIN employee e ON e.id = s.employee_id
            ORDER BY s.id DESC
            LIMIT :limit
            """;

    private final DatabaseClient database;

    public InsightsRepository(DatabaseClient database) {
        this.database = database;
    }

    public Flux<PayFigures> findPayFigures(LocalDate today) {
        return database.sql(PAY_FIGURES).bind("today", today).mapProperties(PayFigures.class).all();
    }

    public Mono<LocalDate> findExchangeRateDate() {
        return database.sql("SELECT max(as_of) FROM exchange_rate").mapValue(LocalDate.class).one();
    }

    public Flux<RecentChangeResponse> findRecentChanges(int limit) {
        return database.sql(RECENT_CHANGES).bind("limit", limit).mapProperties(RecentChangeResponse.class).all();
    }
}
