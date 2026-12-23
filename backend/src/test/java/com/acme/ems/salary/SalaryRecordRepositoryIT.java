package com.acme.ems.salary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.acme.ems.PostgresTestConfiguration;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Transactional
class SalaryRecordRepositoryIT {

    private static final LocalDate HIRED = LocalDate.of(2024, 1, 15);

    @Autowired
    SalaryRecordRepository repository;

    @Autowired
    JdbcClient jdbc;

    long employeeId;

    @BeforeEach
    void addEmployee() {
        employeeId = jdbc.sql("""
                        INSERT INTO employee (employee_code, full_name, email, country_code,
                                              department, job_title, level, hire_date)
                        VALUES ('E1', 'Test Person', 'test@example.com', 'US',
                                'Engineering', 'Engineer', 'L2', :hired)
                        RETURNING id
                        """)
                .param("hired", HIRED)
                .query(Long.class)
                .single();
    }

    @Test
    void savedEntriesAreReadBackThroughTheHistoryRules() {
        repository.save(entry("50000.25", "USD", HIRED, SalaryReason.HIRE));
        repository.save(entry("51000.25", "USD", HIRED, SalaryReason.CORRECTION));

        SalaryHistory history = new SalaryHistory(repository.findByEmployeeId(employeeId));

        assertThat(history.newestFirst()).hasSize(2);
        assertThat(history.currentOn(HIRED)).get().satisfies(current -> {
            assertThat(current.getAnnualAmount()).isEqualByComparingTo("51000.25");
            assertThat(current.getCreatedAt()).isNotNull();
        });
    }

    @Test
    void rejectsACurrencyWithoutAnExchangeRate() {
        assertThatExceptionOfType(DataIntegrityViolationException.class)
                .isThrownBy(() -> repository.save(entry("50000", "XXX", HIRED, SalaryReason.HIRE)));
    }

    private SalaryRecord entry(String amount, String currency, LocalDate date, SalaryReason reason) {
        return new SalaryRecord(
                employeeId, new SalaryChange(new BigDecimal(amount), currency, date, reason), "hr");
    }
}
