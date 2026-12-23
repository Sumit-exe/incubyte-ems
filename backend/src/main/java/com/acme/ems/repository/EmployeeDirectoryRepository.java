package com.acme.ems.repository;

import com.acme.ems.dto.response.EmployeeResponse;
import com.acme.ems.dto.response.PageResponse;
import com.acme.ems.model.EmployeeSearch;
import com.acme.ems.model.TakenIdentifiers;
import io.r2dbc.spi.Parameters;
import io.r2dbc.spi.R2dbcType;
import java.time.LocalDate;
import java.util.List;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Reads employees, each together with their current salary in one query. */
@Repository
public class EmployeeDirectoryRepository {

    /**
     * Pay is looked up only for the employees chosen by the inner query, so a page of 25 costs
     * 25 index lookups however many people match.
     */
    private static final String WITH_CURRENT_PAY = """
            SELECT e.id, e.employee_code, e.full_name, e.email, e.country_code, e.department,
                   e.job_title, e.level, e.hire_date, e.termination_date,
                   (e.termination_date IS NULL OR e.termination_date >= :today) AS active,
                   pay.annual_amount, pay.currency
            FROM (%s) e
            LEFT JOIN LATERAL (
                SELECT s.annual_amount, s.currency
                FROM salary_record s
                WHERE s.employee_id = e.id AND s.effective_date <= :today
                ORDER BY s.effective_date DESC, s.id DESC
                LIMIT 1
            ) pay ON true
            """;

    private static final String FIND_ONE = WITH_CURRENT_PAY.formatted("SELECT * FROM employee WHERE id = :id");

    /** Uses the unique indexes on code and lower-case email. */
    private static final String FIND_TAKEN = """
            SELECT EXISTS (SELECT 1 FROM employee
                           WHERE employee_code = :code AND id IS DISTINCT FROM :exceptId) AS code_taken,
                   EXISTS (SELECT 1 FROM employee
                           WHERE lower(email) = lower(:email) AND id IS DISTINCT FROM :exceptId) AS email_taken
            """;

    private final DatabaseClient database;

    public EmployeeDirectoryRepository(DatabaseClient database) {
        this.database = database;
    }

    public Mono<EmployeeResponse> findById(Long id, LocalDate today) {
        return database.sql(FIND_ONE)
                .bind("id", id)
                .bind("today", today)
                .mapProperties(EmployeeResponse.class)
                .one();
    }

    /** @param exceptId the employee being edited, or null when adding one */
    public Mono<TakenIdentifiers> findTaken(String code, String email, Long exceptId) {
        return database.sql(FIND_TAKEN)
                .bind("code", code)
                .bind("email", email)
                .bind("exceptId", Parameters.in(R2dbcType.BIGINT, exceptId))
                .mapProperties(TakenIdentifiers.class)
                .one();
    }

    public Mono<PageResponse<EmployeeResponse>> search(EmployeeSearch search, LocalDate today) {
        EmployeeFilter filter = EmployeeFilter.of(search, today);
        return Mono.zip(page(search, filter, today), count(filter),
                (items, total) -> new PageResponse<>(items, total, search.page(), search.size()));
    }

    /** Everyone who matches, one by one, whatever page the search asks for. */
    public Flux<EmployeeResponse> findAll(EmployeeSearch search, LocalDate today) {
        EmployeeFilter filter = EmployeeFilter.of(search, today);
        String sql = WITH_CURRENT_PAY.formatted("SELECT * FROM employee " + filter.whereClause()) + orderBy(search);
        return database.sql(sql)
                .bindValues(filter.params())
                .bind("today", today)
                .mapProperties(EmployeeResponse.class)
                .all();
    }

    private Mono<List<EmployeeResponse>> page(EmployeeSearch search, EmployeeFilter filter, LocalDate today) {
        String direction = search.descending() ? "DESC" : "ASC";
        String column = search.sort().column();
        String page = "SELECT * FROM employee %1$s ORDER BY %2$s %3$s, id %3$s LIMIT :size OFFSET :offset"
                .formatted(filter.whereClause(), column, direction);
        String sql = WITH_CURRENT_PAY.formatted(page) + orderBy(search);
        return database.sql(sql)
                .bindValues(filter.params())
                .bind("today", today)
                .bind("size", search.size())
                .bind("offset", search.offset())
                .mapProperties(EmployeeResponse.class)
                .all()
                .collectList();
    }

    private static String orderBy(EmployeeSearch search) {
        return " ORDER BY e.%1$s %2$s, e.id %2$s"
                .formatted(search.sort().column(), search.descending() ? "DESC" : "ASC");
    }

    private Mono<Long> count(EmployeeFilter filter) {
        return database.sql("SELECT count(*) FROM employee " + filter.whereClause())
                .bindValues(filter.params())
                .mapValue(Long.class)
                .one();
    }
}
