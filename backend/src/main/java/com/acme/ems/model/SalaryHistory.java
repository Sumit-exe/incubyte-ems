package com.acme.ems.model;

import com.acme.ems.entity.SalaryRecord;
import com.acme.ems.enums.SalaryState;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** One employee's salary entries, and how to read them. Immutable. */
public final class SalaryHistory {

    /** On the same date, the entry saved later (higher id) replaces the earlier one. */
    private static final Comparator<SalaryRecord> NEWEST_FIRST =
            Comparator.comparing(SalaryRecord::effectiveDate)
                    .thenComparing(SalaryRecord::id)
                    .reversed();

    private final List<SalaryRecord> newestFirst;

    public SalaryHistory(Collection<SalaryRecord> records) {
        this.newestFirst = records.stream().sorted(NEWEST_FIRST).toList();
    }

    public SalaryHistory with(SalaryRecord added) {
        return new SalaryHistory(Stream.concat(newestFirst.stream(), Stream.of(added)).toList());
    }

    public List<SalaryRecord> newestFirst() {
        return newestFirst;
    }

    public boolean isEmpty() {
        return newestFirst.isEmpty();
    }

    public boolean hasEntryOn(LocalDate date) {
        return newestFirst.stream().anyMatch(entry -> entry.effectiveDate().equals(date));
    }

    /** The salary in force on a date; empty before the first entry takes effect. */
    public Optional<SalaryRecord> currentOn(LocalDate date) {
        return newestFirst.stream()
                .filter(entry -> !entry.effectiveDate().isAfter(date))
                .findFirst();
    }

    public SalaryState stateOf(SalaryRecord entry, LocalDate today) {
        if (isReplaced(entry)) {
            return SalaryState.REPLACED;
        }
        if (entry.effectiveDate().isAfter(today)) {
            return SalaryState.SCHEDULED;
        }
        return currentOn(today).orElseThrow().equals(entry) ? SalaryState.CURRENT : SalaryState.PAST;
    }

    private boolean isReplaced(SalaryRecord entry) {
        SalaryRecord latestOnDate = newestFirst.stream()
                .filter(other -> other.effectiveDate().equals(entry.effectiveDate()))
                .findFirst()
                .orElse(entry);
        return !latestOnDate.equals(entry);
    }
}
