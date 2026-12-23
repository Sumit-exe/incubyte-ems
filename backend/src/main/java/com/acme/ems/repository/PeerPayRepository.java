package com.acme.ems.repository;

import com.acme.ems.dto.response.PageResponse;
import com.acme.ems.dto.response.PayOutlierResponse;
import com.acme.ems.dto.response.RolePayResponse;
import com.acme.ems.dto.response.UnchangedPayResponse;
import com.acme.ems.enums.PeerPosition;
import com.acme.ems.model.AttentionSearch;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.r2dbc.core.DatabaseClient.GenericExecuteSpec;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Compares what active employees are paid today with others doing the same job.
 *
 * <p>Peers share a country, job title and level. They are compared in US dollars, because someone
 * can be paid in another currency than their peers.
 */
@Repository
public class PeerPayRepository {

    private static final String CURRENT_PAY = """
            WITH current_pay AS (
                SELECT DISTINCT ON (s.employee_id)
                       e.id AS employee_id, e.employee_code, e.full_name, e.country_code, e.department,
                       e.job_title, e.level, s.annual_amount, s.currency, s.effective_date,
                       r.rate_to_usd, s.annual_amount * r.rate_to_usd AS usd
                FROM salary_record s
                JOIN employee e ON e.id = s.employee_id
                JOIN exchange_rate r ON r.currency = s.currency
                WHERE s.effective_date <= :today
                  AND (e.termination_date IS NULL OR e.termination_date >= :today)
                ORDER BY s.employee_id, s.effective_date DESC, s.id DESC
            )
            """;

    private static final String ROLES = CURRENT_PAY + """
            , role AS (
                SELECT job_title, level, count(*) AS employees,
                       mode() WITHIN GROUP (ORDER BY currency) AS currency,
                       min(usd) AS minimum, max(usd) AS maximum,
                       percentile_cont(0.5) WITHIN GROUP (ORDER BY usd)::numeric AS median
                FROM current_pay
                WHERE country_code = :country
                GROUP BY job_title, level
            )
            SELECT job_title, level, employees, currency,
                   round(minimum / rate_to_usd, 2) AS minimum,
                   round(median / rate_to_usd, 2) AS median,
                   round(maximum / rate_to_usd, 2) AS maximum
            FROM role
            JOIN exchange_rate USING (currency)
            ORDER BY job_title, level
            """;

    /**
     * MATERIALIZED makes PostgreSQL work out the medians once. It could otherwise do so again for
     * every employee, which takes minutes.
     */
    private static final String OUTLIERS = CURRENT_PAY + """
            , peer_group AS MATERIALIZED (
                SELECT country_code, job_title, level, count(*) AS peers,
                       percentile_cont(0.5) WITHIN GROUP (ORDER BY usd)::numeric AS median
                FROM current_pay
                GROUP BY country_code, job_title, level
                HAVING count(*) >= :fewestPeers
            ), listed AS (
                SELECT current_pay.*, peers,
                       round(median / rate_to_usd, 2) AS peer_median,
                       (usd / median - 1) * 100 AS difference
                FROM current_pay
                JOIN peer_group USING (country_code, job_title, level)
                WHERE (%s)%s
            )
            """;

    private static final String ABOVE = "usd > median * (1 + :limit / 100.0)";
    private static final String BELOW = "usd < median * (1 - :limit / 100.0)";

    private static final String UNCHANGED = CURRENT_PAY + """
            , listed AS (
                SELECT * FROM current_pay
                WHERE effective_date <= :unchangedSince%s
            )
            """;

    private static final String COUNT = " SELECT count(*) FROM listed";

    private static final String PAGE_OF_OUTLIERS = """
             SELECT *, round(difference, 1) AS difference_percent
            FROM listed
            ORDER BY abs(difference) DESC, employee_id
            LIMIT :size OFFSET :offset
            """;

    private static final String PAGE_OF_UNCHANGED = """
             SELECT *, effective_date AS unchanged_since
            FROM listed
            ORDER BY effective_date, employee_id
            LIMIT :size OFFSET :offset
            """;

    private final DatabaseClient database;

    public PeerPayRepository(DatabaseClient database) {
        this.database = database;
    }

    public Flux<RolePayResponse> findRoles(String country, LocalDate today) {
        return database.sql(ROLES)
                .bind("country", country)
                .bind("today", today)
                .mapProperties(RolePayResponse.class)
                .all();
    }

    /**
     * Those furthest from their peers first.
     *
     * @param limit how many percent from the median is still normal
     * @param fewestPeers smaller groups are left out, because their median says little
     * @param position null for both sides
     */
    public Mono<PageResponse<PayOutlierResponse>> findOutliers(
            AttentionSearch search, PeerPosition position, BigDecimal limit, int fewestPeers, LocalDate today) {
        String side = switch (position) {
            case ABOVE -> ABOVE;
            case BELOW -> BELOW;
            case null -> ABOVE + " OR " + BELOW;
        };
        String list = OUTLIERS.formatted(side, conditions(search));
        return page(list, PAGE_OF_OUTLIERS, PayOutlierResponse.class, search, sql -> sql
                .bind("limit", limit)
                .bind("fewestPeers", fewestPeers)
                .bind("today", today));
    }

    /** Those waiting longest first. */
    public Mono<PageResponse<UnchangedPayResponse>> findUnchanged(
            AttentionSearch search, LocalDate unchangedSince, LocalDate today) {
        String list = UNCHANGED.formatted(conditions(search));
        return page(list, PAGE_OF_UNCHANGED, UnchangedPayResponse.class, search, sql -> sql
                .bind("unchangedSince", unchangedSince)
                .bind("today", today));
    }

    private interface Binder {
        GenericExecuteSpec bind(GenericExecuteSpec sql);
    }

    /** Reads a page and the total at the same time. */
    private <T> Mono<PageResponse<T>> page(
            String list, String page, Class<T> type, AttentionSearch search, Binder binder) {
        Mono<Long> total = binder.bind(filtered(list + COUNT, search)).mapValue(Long.class).one();
        return binder.bind(filtered(list + page, search))
                .bind("size", search.size())
                .bind("offset", search.offset())
                .mapProperties(type)
                .all()
                .collectList()
                .zipWith(total, (items, count) -> new PageResponse<>(items, count, search.page(), search.size()));
    }

    /** Only the filters in use, because PostgreSQL plans poorly for ones that may be empty. */
    private static String conditions(AttentionSearch search) {
        return (search.country() == null ? "" : " AND country_code = :country")
                + (search.department() == null ? "" : " AND department = :department");
    }

    private GenericExecuteSpec filtered(String sql, AttentionSearch search) {
        GenericExecuteSpec query = database.sql(sql);
        if (search.country() != null) {
            query = query.bind("country", search.country());
        }
        return search.department() == null ? query : query.bind("department", search.department());
    }
}
