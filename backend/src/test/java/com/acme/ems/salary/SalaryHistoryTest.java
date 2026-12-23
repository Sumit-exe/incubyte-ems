package com.acme.ems.salary;

import static com.acme.ems.salary.SalaryReason.CORRECTION;
import static com.acme.ems.salary.SalaryReason.HIRE;
import static com.acme.ems.salary.SalaryReason.MERIT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.acme.ems.common.FieldException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

class SalaryHistoryTest {

    private static final LocalDate HIRED = LocalDate.of(2024, 1, 15);
    private static final LocalDate RAISE = LocalDate.of(2025, 4, 1);
    private static final EmploymentPeriod EMPLOYED = new EmploymentPeriod(HIRED, null);

    private final SalaryRecord starting = saved(1, "50000", HIRED, HIRE);
    private final SalaryRecord raise = saved(2, "55000", RAISE, MERIT);

    @Nested
    class CurrentSalary {

        @Test
        void isEmptyBeforeTheFirstEntry() {
            assertThat(history(starting).currentOn(HIRED.minusDays(1))).isEmpty();
        }

        @Test
        void changesOnTheEffectiveDateItself() {
            SalaryHistory history = history(starting, raise);

            assertThat(history.currentOn(RAISE.minusDays(1))).contains(starting);
            assertThat(history.currentOn(RAISE)).contains(raise);
        }

        @Test
        void usesTheCorrectionWhenADateWasCorrected() {
            SalaryRecord correction = saved(3, "56000", RAISE, CORRECTION);

            assertThat(history(correction, starting, raise).currentOn(RAISE)).contains(correction);
        }

        @Test
        void isNotAffectedByCorrectingAnOlderEntry() {
            SalaryRecord correction = saved(3, "51000", HIRED, CORRECTION);

            assertThat(history(starting, raise, correction).currentOn(RAISE)).contains(raise);
        }
    }

    @Test
    void listsNewestFirstAndKeepsCorrectedEntries() {
        SalaryRecord correction = saved(3, "51000", HIRED, CORRECTION);

        assertThat(history(starting, raise, correction).newestFirst())
                .containsExactly(raise, correction, starting);
    }

    @Test
    void labelsEachEntry() {
        SalaryRecord correction = saved(3, "51000", HIRED, CORRECTION);
        SalaryRecord scheduled = saved(4, "60000", RAISE.plusYears(1), MERIT);
        SalaryHistory history = history(starting, raise, correction, scheduled);

        assertThat(history.newestFirst())
                .extracting(entry -> history.stateOf(entry, RAISE))
                .containsExactly(
                        SalaryHistory.State.SCHEDULED,
                        SalaryHistory.State.CURRENT,
                        SalaryHistory.State.PAST,
                        SalaryHistory.State.REPLACED);
    }

    @Nested
    class AddingAChange {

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

            assertThatCode(() -> history.checkCanAdd(change("55000", lastDay, MERIT), ended))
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
    }

    private static void assertAccepted(SalaryHistory history, SalaryChange change) {
        assertThatCode(() -> history.checkCanAdd(change, EMPLOYED)).doesNotThrowAnyException();
    }

    private static void assertRejected(SalaryHistory history, SalaryChange change, String field) {
        assertRejected(history, change, EMPLOYED, field);
    }

    private static void assertRejected(
            SalaryHistory history, SalaryChange change, EmploymentPeriod employment, String field) {
        assertThatExceptionOfType(FieldException.class)
                .isThrownBy(() -> history.checkCanAdd(change, employment))
                .satisfies(e -> assertThat(e.getField()).isEqualTo(field));
    }

    private static SalaryHistory history(SalaryRecord... entries) {
        return new SalaryHistory(List.of(entries));
    }

    private static SalaryChange change(String amount, LocalDate date, SalaryReason reason) {
        return new SalaryChange(new BigDecimal(amount), "USD", date, reason);
    }

    /** Ids normally come from the database, so tests set them directly. */
    private static SalaryRecord saved(long id, String amount, LocalDate date, SalaryReason reason) {
        SalaryRecord entry = new SalaryRecord(1L, change(amount, date, reason), "hr");
        ReflectionTestUtils.setField(entry, "id", id);
        return entry;
    }
}
