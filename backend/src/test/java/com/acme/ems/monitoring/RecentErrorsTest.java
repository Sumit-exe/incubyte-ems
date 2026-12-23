package com.acme.ems.monitoring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class RecentErrorsTest {

    private static final Instant NOON = Instant.parse("2026-01-01T12:00:00Z");

    private final Clock clock = mock();
    private final RecentErrors errors = new RecentErrors(clock);

    @Test
    void forgetsErrorsAfterAnHour() {
        when(clock.instant()).thenReturn(NOON);
        errors.add();
        when(clock.instant()).thenReturn(NOON.plusSeconds(1800));
        errors.add();
        assertThat(errors.count()).isEqualTo(2);

        when(clock.instant()).thenReturn(NOON.plusSeconds(3601));
        assertThat(errors.count()).isEqualTo(1);
    }

    @Test
    void doesNotGrowWithoutLimit() {
        when(clock.instant()).thenReturn(NOON);
        IntStream.range(0, 500).forEach(i -> errors.add());

        assertThat(errors.count()).isEqualTo(RecentErrors.MOST);
    }
}
