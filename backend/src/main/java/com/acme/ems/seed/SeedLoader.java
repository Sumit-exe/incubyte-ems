package com.acme.ems.seed;

import com.acme.ems.salary.SalaryChange;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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
    private static final int BATCH_SIZE = 1_000;
    private static final Logger log = LoggerFactory.getLogger(SeedLoader.class);

    private final JdbcTemplate jdbc;
    private final Clock clock;

    SeedLoader(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM employee)", Boolean.class)) {
            log.info("Seeding skipped: employees already exist");
            return;
        }
        long start = System.nanoTime();
        List<SeedEmployee> employees = new SeedGenerator(LocalDate.now(clock)).generate(EMPLOYEE_COUNT);
        insertEmployees(employees);
        int salaryCount = insertSalaries(employees);
        log.info("Seeded {} employees and {} salary entries in {} ms",
                employees.size(), salaryCount, (System.nanoTime() - start) / 1_000_000);
    }

    private void insertEmployees(List<SeedEmployee> employees) {
        jdbc.batchUpdate("""
                INSERT INTO employee (employee_code, full_name, email, country_code, department,
                                      job_title, level, hire_date, termination_date)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, employees, BATCH_SIZE, (statement, employee) -> {
            statement.setString(1, employee.code());
            statement.setString(2, employee.fullName());
            statement.setString(3, employee.email());
            statement.setString(4, employee.countryCode());
            statement.setString(5, employee.department());
            statement.setString(6, employee.jobTitle());
            statement.setString(7, employee.level());
            statement.setObject(8, employee.hireDate());
            statement.setObject(9, employee.terminationDate());
        });
    }

    private int insertSalaries(List<SeedEmployee> employees) {
        record Row(long employeeId, SalaryChange salary) {
        }
        Map<String, Long> idsByCode = new HashMap<>();
        jdbc.query("SELECT employee_code, id FROM employee",
                row -> { idsByCode.put(row.getString(1), row.getLong(2)); });
        List<Row> rows = employees.stream()
                .flatMap(employee -> employee.salaries().stream()
                        .map(salary -> new Row(idsByCode.get(employee.code()), salary)))
                .toList();

        jdbc.batchUpdate("""
                INSERT INTO salary_record (employee_id, annual_amount, currency, effective_date,
                                           reason, created_by)
                VALUES (?, ?, ?, ?, ?, ?)
                """, rows, BATCH_SIZE, (statement, row) -> {
            statement.setLong(1, row.employeeId());
            statement.setBigDecimal(2, row.salary().annualAmount());
            statement.setString(3, row.salary().currency());
            statement.setObject(4, row.salary().effectiveDate());
            statement.setString(5, row.salary().reason().name());
            statement.setString(6, CREATED_BY);
        });
        return rows.size();
    }
}
