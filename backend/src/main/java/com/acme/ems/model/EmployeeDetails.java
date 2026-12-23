package com.acme.ems.model;

/** The parts of an employee record that can be edited at any time. Typed text is trimmed. */
public record EmployeeDetails(
        String employeeCode,
        String fullName,
        String email,
        String countryCode,
        String department,
        String jobTitle,
        String level) {

    public EmployeeDetails {
        employeeCode = employeeCode.strip();
        fullName = fullName.strip();
        email = email.strip();
        jobTitle = jobTitle.strip();
    }
}
