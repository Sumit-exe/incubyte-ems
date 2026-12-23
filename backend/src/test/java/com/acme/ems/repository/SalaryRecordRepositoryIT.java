package com.acme.ems.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.ems.entity.SalaryRecord;
import com.acme.ems.enums.SalaryReason;
import com.acme.ems.model.SalaryChange;
import com.acme.ems.model.SalaryHistory;
import com.acme.ems.support.ApiTest;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import reactor.test.StepVerifier;

class SalaryRecordRepositoryIT extends ApiTest {

    private static final LocalDate HIRED = LocalDate.of(2024, 1, 15);
    private static final Instant NOW = Instant.parse("2026-01-02T03:04:05.678901Z");

    @Autowired
    SalaryRecordRepository repository;

    long employeeId;

    @BeforeEach
    void addEmployee() {
        employeeId = database.sql("""
                        INSERT INTO employee (employee_code, full_name, email, country_code,
                                              department, job_title, level, hire_date)
                        VALUES ('E1', 'Test Person', 'test@example.com', 'US',
                                'Engineering', 'Engineer', 'L2', :hired)
                        RETURNING id
                        """)
                .bind("hired", HIRED)
                .mapValue(Long.class).one().block();
    }

    @Test
    void savedEntriesAreReadBackThroughTheHistoryRules() {
        repository.save(entry("50000.25", "USD", HIRED, SalaryReason.HIRE)).block();
        repository.save(entry("51000.25", "USD", HIRED, SalaryReason.CORRECTION)).block();

        SalaryHistory history = new SalaryHistory(repository.findByEmployeeId(employeeId).collectList().block());

        assertThat(history.newestFirst()).hasSize(2);
        assertThat(history.currentOn(HIRED)).get().satisfies(current -> {
            assertThat(current.annualAmount()).isEqualByComparingTo("51000.25");
            assertThat(current.createdAt()).isEqualTo(NOW);
        });
    }

    @Test
    void rejectsACurrencyWithoutAnExchangeRate() {
        repository.save(entry("50000", "XXX", HIRED, SalaryReason.HIRE))
                .as(StepVerifier::create)
                .verifyError(DataIntegrityViolationException.class);
    }

    private SalaryRecord entry(String amount, String currency, LocalDate date, SalaryReason reason) {
        return SalaryRecord.of(employeeId, new SalaryChange(new BigDecimal(amount), currency, date, reason), "hr", NOW);
    }
}
