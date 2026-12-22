package com.acme.ems.salary;

import java.time.LocalDate;

/** When someone works here. {@code lastDay} is null while they are employed. */
public record EmploymentPeriod(LocalDate firstDay, LocalDate lastDay) {

    boolean includes(LocalDate date) {
        return !date.isBefore(firstDay) && (lastDay == null || !date.isAfter(lastDay));
    }
}
