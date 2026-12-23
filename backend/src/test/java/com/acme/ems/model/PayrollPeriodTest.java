package com.acme.ems.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.acme.ems.exception.FieldException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PayrollPeriodTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 31);

    @Test
    void coversTheLastTwelveMonthsByDefault() {
        assertThat(PayrollPeriod.of(null, null, TODAY).days())
                .hasSize(13)
                .startsWith(LocalDate.of(2025, 3, 31), LocalDate.of(2025, 4, 30), LocalDate.of(2025, 5, 31))
                .endsWith(LocalDate.of(2026, 2, 28), TODAY);
    }

    @ParameterizedTest
    @CsvSource({
        "2026-03-30, 2",   // daily
        "2026-02-28, 32",
        "2025-09-30, 27",  // weekly
        "2023-03-31, 37",  // monthly
        "2016-03-31, 41",  // every three months
        "2025-03-15, 14"   // the start is included when it falls between steps
    })
    void takesLargerStepsForLongerPeriods(LocalDate from, int points) {
        assertThat(PayrollPeriod.of(from, TODAY, TODAY).days())
                .hasSize(points).startsWith(from).endsWith(TODAY).isSorted().doesNotHaveDuplicates();
    }

    @ParameterizedTest
    @CsvSource({"2026-01-01, 2026-04-01", "2026-01-01, 2026-01-01", "2026-02-01, 2026-01-01", "2016-03-30, 2026-03-31"})
    void refusesAPeriodThatCannotBeShown(LocalDate from, LocalDate to) {
        assertThatExceptionOfType(FieldException.class).isThrownBy(() -> PayrollPeriod.of(from, to, TODAY));
    }
}
