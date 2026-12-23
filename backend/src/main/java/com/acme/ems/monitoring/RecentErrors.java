package com.acme.ems.monitoring;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import org.springframework.stereotype.Component;

/** Counts unexpected errors of the last hour, so a check from outside can raise an alert. */
@Component
public class RecentErrors {

    static final Duration WINDOW = Duration.ofHours(1);
    /** Enough to tell one error from many, without growing during an outage. */
    static final int MOST = 100;

    private final Deque<Instant> times = new ArrayDeque<>();
    private final Clock clock;

    RecentErrors(Clock clock) {
        this.clock = clock;
    }

    synchronized void add() {
        if (times.size() == MOST) {
            times.removeFirst();
        }
        times.addLast(clock.instant());
    }

    /** At most {@value #MOST}, even if there were more. */
    public synchronized int count() {
        Instant start = clock.instant().minus(WINDOW);
        times.removeIf(time -> time.isBefore(start));
        return times.size();
    }
}
