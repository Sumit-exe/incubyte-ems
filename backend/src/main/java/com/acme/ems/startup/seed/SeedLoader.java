package com.acme.ems.startup.seed;

import com.acme.ems.model.SalaryChange;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.r2dbc.core.DatabaseClient.GenericExecuteSpec;
import org.springframework.stereotype.Component;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

/**
 * Fills an empty employee table with synthetic people at startup.
 *
 * <p>Off unless {@code app.seed.on-start} is true. It never adds to or changes existing employees.
 */
@Component
@ConditionalOnProperty("app.seed.on-start")
class SeedLoader implements ApplicationRunner {

    static final int EMPLOYEE_COUNT = 10_000;

    /** Shown as the author of each generated salary entry. */
    private static final String CREATED_BY = "seed script";
    private static final Logger log = LoggerFactory.getLogger(SeedLoader.class);

    /** One statement for everyone: each column arrives as an array, and unnest turns them into rows. */
    private static final String INSERT_EMPLOYEES = """
            INSERT INTO employee (employee_code, full_name, email, country_code, department,
                                  job_title, level, hire_date, termination_date)
            SELECT * FROM unnest(:codes::text[], :names::text[], :emails::text[], :countries::text[],
                                 :departments::text[], :titles::text[], :levels::text[],
                                 :hireDates::date[], :lastDays::date[])
            """;

    /** Keeps the generated order, because on equal dates the higher id wins. */
    private static final String INSERT_SALARIES = """
            INSERT INTO salary_record (employee_id, annual_amount, currency, effective_date, reason, created_by)
            SELECT e.id, s.amount, s.currency, s.effective_date, s.reason, :createdBy
            FROM unnest(:codes::text[], :amounts::numeric[], :currencies::text[], :dates::date[], :reasons::text[])
                 WITH ORDINALITY AS s (code, amount, currency, effective_date, reason, position)
            JOIN employee e ON e.employee_code = s.code
            ORDER BY s.position
            """;

    private record SalaryRow(String employeeCode, SalaryChange salary) {
    }

    private final DatabaseClient database;
    private final TransactionalOperator transaction;
    private final Clock clock;

    SeedLoader(DatabaseClient database, TransactionalOperator transaction, Clock clock) {
        this.database = database;
        this.transaction = transaction;
        this.clock = clock;
    }

    /** Waits for the result, as startup should: this is the main thread, not one serving requests. */
    @Override
    public void run(ApplicationArguments args) {
        database.sql("SELECT EXISTS (SELECT 1 FROM employee)")
                .mapValue(Boolean.class)
                .one()
                .flatMap(exists -> exists ? skip() : load())
                .as(transaction::transactional)
                .block();
    }

    private Mono<Void> skip() {
        return Mono.fromRunnable(() -> log.info("Seeding skipped: employees already exist"));
    }

    private Mono<Void> load() {
        long start = System.nanoTime();
        List<SeedEmployee> employees = new SeedGenerator(LocalDate.now(clock)).generate(EMPLOYEE_COUNT);
        List<SalaryRow> salaries = employees.stream()
                .flatMap(employee -> employee.salaries().stream()
                        .map(salary -> new SalaryRow(employee.code(), salary)))
                .toList();
        return insertEmployees(employees)
                .then(insertSalaries(salaries))
                .then(Mono.fromRunnable(() -> log.info("Seeded {} employees and {} salary entries in {} ms",
                        employees.size(), salaries.size(), (System.nanoTime() - start) / 1_000_000)));
    }

    private Mono<Void> insertEmployees(List<SeedEmployee> employees) {
        GenericExecuteSpec insert = database.sql(INSERT_EMPLOYEES)
                .bind("codes", column(employees, SeedEmployee::code, String[]::new))
                .bind("names", column(employees, SeedEmployee::fullName, String[]::new))
                .bind("emails", column(employees, SeedEmployee::email, String[]::new))
                .bind("countries", column(employees, SeedEmployee::countryCode, String[]::new))
                .bind("departments", column(employees, SeedEmployee::department, String[]::new))
                .bind("titles", column(employees, SeedEmployee::jobTitle, String[]::new))
                .bind("levels", column(employees, SeedEmployee::level, String[]::new))
                .bind("hireDates", column(employees, SeedEmployee::hireDate, LocalDate[]::new))
                .bind("lastDays", column(employees, SeedEmployee::terminationDate, LocalDate[]::new));
        return insert.then();
    }

    private Mono<Void> insertSalaries(List<SalaryRow> rows) {
        return database.sql(INSERT_SALARIES)
                .bind("codes", column(rows, SalaryRow::employeeCode, String[]::new))
                .bind("amounts", column(rows, row -> row.salary().annualAmount(), BigDecimal[]::new))
                .bind("currencies", column(rows, row -> row.salary().currency(), String[]::new))
                .bind("dates", column(rows, row -> row.salary().effectiveDate(), LocalDate[]::new))
                .bind("reasons", column(rows, row -> row.salary().reason().name(), String[]::new))
                .bind("createdBy", CREATED_BY)
                .then();
    }

    private static <T, V> V[] column(
            List<T> rows, Function<T, V> value, IntFunction<V[]> newArray) {
        return rows.stream().map(value).toArray(newArray);
    }
}
