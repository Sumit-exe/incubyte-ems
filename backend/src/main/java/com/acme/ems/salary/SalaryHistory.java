package com.acme.ems.salary;

import com.acme.ems.common.FieldException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** One employee's salary entries and the rules for reading and extending them. */
public class SalaryHistory {

    public enum State {
        CURRENT,
        /** Takes effect after today. */
        SCHEDULED,
        /** Corrected by a later entry on the same date. */
        REPLACED,
        PAST
    }

    /** On the same date, the entry saved later (higher id) replaces the earlier one. */
    private static final Comparator<SalaryRecord> NEWEST_FIRST =
            Comparator.comparing(SalaryRecord::getEffectiveDate)
                    .thenComparing(SalaryRecord::getId)
                    .reversed();

    private static final int MAX_DECIMALS = 2;

    private final List<SalaryRecord> newestFirst;

    public SalaryHistory(Collection<SalaryRecord> records) {
        this.newestFirst = records.stream().sorted(NEWEST_FIRST).toList();
    }

    public List<SalaryRecord> newestFirst() {
        return newestFirst;
    }

    /** The salary in force on a date; empty before the first entry takes effect. */
    public Optional<SalaryRecord> currentOn(LocalDate date) {
        return newestFirst.stream()
                .filter(entry -> !entry.getEffectiveDate().isAfter(date))
                .findFirst();
    }

    public State stateOf(SalaryRecord entry, LocalDate today) {
        boolean replaced = newestFirst.stream()
                .filter(other -> other.getEffectiveDate().equals(entry.getEffectiveDate()))
                .findFirst()
                .filter(latest -> latest != entry)
                .isPresent();
        if (replaced) {
            return State.REPLACED;
        }
        if (entry.getEffectiveDate().isAfter(today)) {
            return State.SCHEDULED;
        }
        return currentOn(today).orElseThrow() == entry ? State.CURRENT : State.PAST;
    }

    /** Throws {@link FieldException} if the change may not be added. */
    public void checkCanAdd(SalaryChange change, EmploymentPeriod employment) {
        checkAmount(change.annualAmount());
        if (!employment.includes(change.effectiveDate())) {
            throw new FieldException(
                    "effectiveDate", "The date must fall within the person's employment.");
        }
        if (newestFirst.isEmpty()) {
            checkStartingSalary(change, employment);
        } else {
            checkLaterEntry(change);
        }
    }

    private static void checkAmount(BigDecimal amount) {
        if (amount.signum() <= 0) {
            throw new FieldException("annualAmount", "Salary must be more than zero.");
        }
        if (amount.stripTrailingZeros().scale() > MAX_DECIMALS) {
            throw new FieldException(
                    "annualAmount", "Salary can have at most two decimal places.");
        }
    }

    private static void checkStartingSalary(SalaryChange change, EmploymentPeriod employment) {
        if (change.reason() != SalaryReason.HIRE) {
            throw new FieldException(
                    "reason", "The first salary entry must have the reason Hire.");
        }
        if (!change.effectiveDate().equals(employment.firstDay())) {
            throw new FieldException(
                    "effectiveDate", "The starting salary must take effect on the hire date.");
        }
    }

    private void checkLaterEntry(SalaryChange change) {
        if (change.reason() == SalaryReason.HIRE) {
            throw new FieldException(
                    "reason", "This person already has a starting salary.");
        }
        boolean dateTaken = newestFirst.stream()
                .anyMatch(entry -> entry.getEffectiveDate().equals(change.effectiveDate()));
        boolean correction = change.reason() == SalaryReason.CORRECTION;
        if (correction && !dateTaken) {
            throw new FieldException(
                    "effectiveDate", "There is no salary entry on this date to correct.");
        }
        if (!correction && dateTaken) {
            throw new FieldException(
                    "effectiveDate",
                    "A salary entry already exists on this date. Use the reason Correction to replace it.");
        }
    }
}
