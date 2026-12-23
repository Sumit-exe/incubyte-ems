package com.acme.ems.service.rule;

import static com.acme.ems.enums.SalaryReason.CORRECTION;
import static com.acme.ems.enums.SalaryReason.HIRE;
import static com.acme.ems.enums.SalaryReason.MERIT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.acme.ems.entity.SalaryRecord;
import com.acme.ems.enums.SalaryReason;
import com.acme.ems.exception.FieldException;
import com.acme.ems.model.EmploymentPeriod;
import com.acme.ems.model.SalaryChange;
import com.acme.ems.model.SalaryHistory;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SalaryRulesTest {

    private static final SalaryRules RULES = new SalaryRules();
    private static final LocalDate HIRED = LocalDate.of(2024, 1, 15);
    private static final LocalDate RAISE = LocalDate.of(2025, 4, 1);
    private static final EmploymentPeriod EMPLOYED = new EmploymentPeriod(HIRED, null);

    private final SalaryRecord starting = saved(1, "50000", HIRED, HIRE);
    private final SalaryRecord raise = saved(2, "55000", RAISE, MERIT);

    @Test
    void acceptsAStartingSalaryOnTheHireDate() {
        assertAccepted(history(), change("50000", HIRED, HIRE));
    }

    @Test
    void acceptsAFutureRaise() {
        assertAccepted(history(starting), change("60000", LocalDate.of(2030, 1, 1), MERIT));
    }

    @Test
    void acceptsACorrectionOfAnExistingEntry() {
        assertAccepted(history(starting, raise), change("56000", RAISE, CORRECTION));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "50000.001"})
    void rejectsAnInvalidAmount(String amount) {
        assertRejected(history(starting), change(amount, RAISE, MERIT), "annualAmount");
    }

    @Test
    void ignoresTrailingZerosWhenCountingDecimals() {
        assertAccepted(history(starting), change("55000.500", RAISE, MERIT));
    }

    @Test
    void rejectsADateBeforeHiring() {
        assertRejected(history(starting), change("55000", HIRED.minusDays(1), MERIT), "effectiveDate");
    }

    @Test
    void allowsALeaverChangesOnlyUpToTheirLastDay() {
        LocalDate lastDay = LocalDate.of(2025, 6, 30);
        EmploymentPeriod ended = new EmploymentPeriod(HIRED, lastDay);
        SalaryHistory history = history(starting);

        assertThatCode(() -> RULES.check(change("55000", lastDay, MERIT), history, ended))
                .doesNotThrowAnyException();
        assertRejected(history, change("55000", lastDay.plusDays(1), MERIT), ended, "effectiveDate");
    }

    @Test
    void rejectsAFirstEntryThatIsNotAHire() {
        assertRejected(history(), change("50000", HIRED, MERIT), "reason");
    }

    @Test
    void rejectsAStartingSalaryAfterTheHireDate() {
        assertRejected(history(), change("50000", HIRED.plusDays(1), HIRE), "effectiveDate");
    }

    @Test
    void rejectsASecondStartingSalary() {
        assertRejected(history(starting), change("55000", RAISE, HIRE), "reason");
    }

    @Test
    void rejectsASecondRaiseOnTheSameDate() {
        assertRejected(history(starting, raise), change("60000", RAISE, MERIT), "effectiveDate");
    }

    @Test
    void rejectsACorrectionWithNothingToCorrect() {
        assertRejected(history(starting), change("60000", RAISE, CORRECTION), "effectiveDate");
    }

    @Test
    void rejectsACurrencyWithoutAnExchangeRate() {
        assertRejected(
                history(starting), new SalaryChange(new BigDecimal("55000"), "XXX", RAISE, MERIT), "currency");
    }

    private static void assertAccepted(SalaryHistory history, SalaryChange change) {
        assertThatCode(() -> RULES.check(change, history, EMPLOYED)).doesNotThrowAnyException();
    }

    private static void assertRejected(SalaryHistory history, SalaryChange change, String field) {
        assertRejected(history, change, EMPLOYED, field);
    }

    private static void assertRejected(
            SalaryHistory history, SalaryChange change, EmploymentPeriod employment, String field) {
        assertThatExceptionOfType(FieldException.class)
                .isThrownBy(() -> RULES.check(change, history, employment))
                .satisfies(e -> assertThat(e.getField()).isEqualTo(field));
    }

    private static SalaryHistory history(SalaryRecord... entries) {
        return new SalaryHistory(List.of(entries));
    }

    private static SalaryChange change(String amount, LocalDate date, SalaryReason reason) {
        return new SalaryChange(new BigDecimal(amount), "USD", date, reason);
    }

    private static SalaryRecord saved(long id, String amount, LocalDate date, SalaryReason reason) {
        return new SalaryRecord(id, 1L, new BigDecimal(amount), "USD", date, reason, "hr", Instant.EPOCH);
    }
}
