package com.acme.ems.util;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

public final class Timestamps {

    /** Now, as precisely as PostgreSQL stores it, so a saved value equals the one read back. */
    public static Instant now(Clock clock) {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    private Timestamps() {
    }
}
