package com.acme.ems.dto.response;

import com.acme.ems.model.ReferenceData;
import com.acme.ems.util.Csv;

/** The employee export: one line per person, with their pay today. */
public final class EmployeeCsv {

    public static final String HEADER = Csv.UTF8_MARK + Csv.row(
            "Employee code", "Full name", "Email", "Country", "Department", "Job title", "Level",
            "Hire date", "Last day", "Yearly salary", "Currency");

    private EmployeeCsv() {
    }

    public static String line(EmployeeResponse employee) {
        return Csv.row(
                employee.employeeCode(), employee.fullName(), employee.email(),
                ReferenceData.ALL.countryName(employee.countryCode()), employee.department(),
                employee.jobTitle(), employee.level(), employee.hireDate(), employee.terminationDate(),
                employee.annualAmount(), employee.currency());
    }
}
