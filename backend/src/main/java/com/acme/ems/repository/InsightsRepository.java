package com.acme.ems.repository;

import com.acme.ems.dto.response.RecentChangeResponse;
import com.acme.ems.model.PayFigures;
import com.acme.ems.model.PayrollPoint;
import com.acme.ems.model.YearActivity;
import java.time.LocalDate;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public class InsightsRepository {

    /** Finds everyone's current pay once, then adds it up in all, by country, by department and by level. */
    private static final String PAY_FIGURES = """
            WITH current_pay AS (
                SELECT DISTINCT ON (s.employee_id)
                       e.country_code, e.department, e.level, s.annual_amount * r.rate_to_usd AS usd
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
                       WHEN GROUPING(level) = 0 THEN 'LEVEL'
                       ELSE 'ORGANIZATION'
                   END AS scope,
                   coalesce(country_code, department, level) AS name,
                   count(*) AS employees,
                   coalesce(round(sum(usd), 2), 0) AS payroll_usd,
                   round(min(usd), 2) AS min_usd,
                   round(percentile_cont(0.5) WITHIN GROUP (ORDER BY usd)::numeric, 2) AS median_usd,
                   round(max(usd), 2) AS max_usd
            FROM current_pay
            GROUP BY GROUPING SETS ((), (country_code), (department), (level))
            ORDER BY payroll_usd DESC, name
            """;

    /**
     * Each salary entry adds its amount on its date, and takes it away when the next one starts or the
     * person has left. Adding up these changes needs one pass, however many dates are asked for.
     * An entry replaced by a correction starts and ends on the same day, so it cancels itself out.
     */
    private static final String PAYROLL_HISTORY = """
            WITH pay AS (
                SELECT s.effective_date AS starts,
                       least(lead(s.effective_date) OVER (
                                 PARTITION BY s.employee_id ORDER BY s.effective_date, s.id),
                             e.termination_date + 1) AS ends,
                       s.annual_amount * r.rate_to_usd AS usd
                FROM salary_record s
                JOIN employee e ON e.id = s.employee_id
                JOIN exchange_rate r ON r.currency = s.currency
            ), days AS (
                SELECT array_agg((:today::date - make_interval(months => ago))::date ORDER BY ago DESC) AS list
                FROM generate_series(0, 12) AS ago
            ), change AS (
                SELECT width_bucket(on_date - 1, days.list) + 1 AS position, -- the first day that includes it
                       sum(people) AS people, sum(usd) AS usd
                FROM (SELECT starts AS on_date, 1 AS people, usd FROM pay
                      UNION ALL
                      SELECT ends, -1, -usd FROM pay WHERE ends IS NOT NULL) AS event, days
                GROUP BY position
            )
            SELECT day.date,
                   coalesce(sum(change.people) OVER so_far, 0)::bigint AS employees,
                   coalesce(round(sum(change.usd) OVER so_far, 2), 0) AS payroll_usd
            FROM days
            CROSS JOIN unnest(days.list) WITH ORDINALITY AS day (date, position)
            LEFT JOIN change ON change.position = day.position
            WINDOW so_far AS (ORDER BY day.position)
            ORDER BY day.position
            """;

    /** Someone has left once their last day is over. */
    private static final String YEAR_ACTIVITY = """
            WITH year AS (SELECT (:today::date - interval '1 year')::date AS start)
            SELECT (SELECT count(*) FROM employee, year
                    WHERE hire_date > year.start AND hire_date <= :today) AS joined,
                   (SELECT count(*) FROM employee, year
                    WHERE termination_date >= year.start AND termination_date < :today) AS departed,
                   (SELECT count(*) FROM salary_record, year
                    WHERE reason IN ('MERIT', 'PROMOTION', 'MARKET_ADJUSTMENT')
                      AND effective_date > year.start AND effective_date <= :today) AS raises
            """;

    /** Newest first by the date a change takes effect; scheduled ones wait for their day. */
    private static final String RECENT_CHANGES = """
            SELECT s.employee_id, e.full_name, s.reason, s.annual_amount, s.currency, s.effective_date
            FROM salary_record s
            JOIN employee e ON e.id = s.employee_id
            WHERE s.effective_date <= :today
            ORDER BY s.effective_date DESC, s.id DESC
            LIMIT :limit
            """;

    private final DatabaseClient database;

    public InsightsRepository(DatabaseClient database) {
        this.database = database;
    }

    public Flux<PayFigures> findPayFigures(LocalDate today) {
        return database.sql(PAY_FIGURES).bind("today", today).mapProperties(PayFigures.class).all();
    }

    /** Oldest first: the same day in each of the last twelve months, then today. */
    public Flux<PayrollPoint> findPayrollHistory(LocalDate today) {
        return database.sql(PAYROLL_HISTORY).bind("today", today).mapProperties(PayrollPoint.class).all();
    }

    public Mono<YearActivity> findYearActivity(LocalDate today) {
        return database.sql(YEAR_ACTIVITY).bind("today", today).mapProperties(YearActivity.class).one();
    }

    public Mono<LocalDate> findExchangeRateDate() {
        return database.sql("SELECT max(as_of) FROM exchange_rate").mapValue(LocalDate.class).one();
    }

    public Flux<RecentChangeResponse> findRecentChanges(LocalDate today, int limit) {
        return database.sql(RECENT_CHANGES)
                .bind("today", today)
                .bind("limit", limit)
                .mapProperties(RecentChangeResponse.class)
                .all();
    }
}
