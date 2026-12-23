package com.acme.ems.model;

import static com.acme.ems.enums.SalaryReason.CORRECTION;
import static com.acme.ems.enums.SalaryReason.HIRE;
import static com.acme.ems.enums.SalaryReason.MERIT;
import static org.assertj.core.api.Assertions.assertThat;

import com.acme.ems.entity.SalaryRecord;
import com.acme.ems.enums.SalaryReason;
import com.acme.ems.enums.SalaryState;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SalaryHistoryTest {

    private static final LocalDate HIRED = LocalDate.of(2024, 1, 15);
    private static final LocalDate RAISE = LocalDate.of(2025, 4, 1);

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
                        SalaryState.SCHEDULED,
                        SalaryState.CURRENT,
                        SalaryState.PAST,
                        SalaryState.REPLACED);
    }

    private static SalaryHistory history(SalaryRecord... entries) {
        return new SalaryHistory(List.of(entries));
    }

    private static SalaryRecord saved(long id, String amount, LocalDate date, SalaryReason reason) {
        return new SalaryRecord(id, 1L, new BigDecimal(amount), "USD", date, reason, "hr", Instant.EPOCH);
    }
}
