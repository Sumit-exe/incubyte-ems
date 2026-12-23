package com.acme.ems.model;

import com.acme.ems.exception.FieldException;
import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** The days for which payroll is shown. */
public record PayrollPeriod(LocalDate from, LocalDate to) {

    private static final int MAX_YEARS = 10;

    /** Without dates: the twelve months up to today. */
    public static PayrollPeriod of(LocalDate from, LocalDate to, LocalDate today) {
        LocalDate end = to == null ? today : to;
        LocalDate start = from == null ? end.minusMonths(12) : from;
        if (end.isAfter(today)) {
            throw new FieldException("to", "The end date cannot be in the future.");
        }
        if (!start.isBefore(end)) {
            throw new FieldException("from", "The start date must be before the end date.");
        }
        if (start.isBefore(end.minusYears(MAX_YEARS))) {
            throw new FieldException("from", "Choose a period of at most " + MAX_YEARS + " years.");
        }
        return new PayrollPeriod(start, end);
    }

    /** Oldest first, always with both ends. Longer periods take larger steps, so a chart stays readable. */
    public List<LocalDate> days() {
        Period step = step();
        List<LocalDate> days = new ArrayList<>();
        // Counted from the end each time: a month before 31 March is 28 February, but two is 31 January.
        for (int i = 0; to.minus(step.multipliedBy(i)).isAfter(from); i++) {
            days.add(to.minus(step.multipliedBy(i)));
        }
        days.add(from);
        return days.reversed();
    }

    private Period step() {
        if (ChronoUnit.DAYS.between(from, to) <= 31) {
            return Period.ofDays(1);
        }
        if (!from.isBefore(to.minusMonths(6))) {
            return Period.ofWeeks(1);
        }
        return Period.ofMonths(from.isBefore(to.minusYears(3)) ? 3 : 1);
    }
}
