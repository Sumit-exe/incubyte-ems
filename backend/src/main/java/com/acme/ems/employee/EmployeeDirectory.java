package com.acme.ems.employee;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Reads employees together with their current salary, in one query. */
@Component
class EmployeeDirectory {

    private static final String SELECT = """
            SELECT e.id, e.employee_code, e.full_name, e.email, e.country_code, e.department,
                   e.job_title, e.level, e.hire_date, e.termination_date,
                   (e.termination_date IS NULL OR e.termination_date >= :today) AS active,
                   current.annual_amount, current.currency
            FROM employee e
            LEFT JOIN LATERAL (
                SELECT s.annual_amount, s.currency
                FROM salary_record s
                WHERE s.employee_id = e.id AND s.effective_date <= :today
                ORDER BY s.effective_date DESC, s.id DESC
                LIMIT 1
            ) current ON true
            """;

    record Page(List<EmployeeView> items, long total, int page, int size) {
    }

    private final JdbcClient jdbc;
    private final Clock clock;

    EmployeeDirectory(JdbcClient jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    Optional<EmployeeView> find(Long id) {
        return jdbc.sql(SELECT + "WHERE e.id = :id")
                .param("id", id)
                .param("today", LocalDate.now(clock))
                .query(EmployeeView.class)
                .optional();
    }

    Page search(EmployeeSearch search) {
        Map<String, Object> params = new HashMap<>();
        params.put("today", LocalDate.now(clock));
        String where = where(search, params);

        long total = jdbc.sql("SELECT count(*) FROM employee e " + where)
                .params(params).query(Long.class).single();

        params.put("size", search.size());
        params.put("offset", search.offset());
        List<EmployeeView> items = jdbc
                .sql(SELECT + where + " ORDER BY " + search.orderBy() + " LIMIT :size OFFSET :offset")
                .params(params).query(EmployeeView.class).list();
        return new Page(items, total, search.page(), search.size());
    }

    private static String where(EmployeeSearch search, Map<String, Object> params) {
        StringBuilder where = new StringBuilder("WHERE true");
        if (hasText(search.search())) {
            where.append(" AND (e.full_name ILIKE :term OR e.email ILIKE :term OR e.employee_code ILIKE :term)");
            params.put("term", "%" + escapeLike(search.search().strip()) + "%");
        }
        if (hasText(search.country())) {
            where.append(" AND e.country_code = :country");
            params.put("country", search.country());
        }
        if (hasText(search.department())) {
            where.append(" AND e.department = :department");
            params.put("department", search.department());
        }
        if (hasText(search.level())) {
            where.append(" AND e.level = :level");
            params.put("level", search.level());
        }
        if (search.active() != null) {
            where.append(search.active()
                    ? " AND (e.termination_date IS NULL OR e.termination_date >= :today)"
                    : " AND e.termination_date < :today");
        }
        return where.toString();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    /** Makes % and _ match themselves instead of acting as wildcards. */
    private static String escapeLike(String term) {
        return term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
