package com.acme.ems.employee;

/** The parts of an employee record that can be edited at any time. */
record EmployeeDetails(
        String employeeCode,
        String fullName,
        String email,
        String countryCode,
        String department,
        String jobTitle,
        String level) {
}
