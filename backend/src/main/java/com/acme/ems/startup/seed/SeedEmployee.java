package com.acme.ems.startup.seed;

import com.acme.ems.model.SalaryChange;
import java.time.LocalDate;
import java.util.List;

/** A synthetic person. Salaries run from oldest to newest. */
record SeedEmployee(
        String code,
        String fullName,
        String email,
        String countryCode,
        String department,
        String jobTitle,
        String level,
        LocalDate hireDate,
        LocalDate terminationDate,
        List<SalaryChange> salaries) {
}
