package com.acme.ems.entity;

import com.acme.ems.model.EmployeeDetails;
import com.acme.ems.model.EmploymentPeriod;
import java.time.LocalDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("employee")
public record Employee(
        @Id Long id, String employeeCode, String fullName, String email, String countryCode,
        String department, String jobTitle, String level, LocalDate hireDate, LocalDate terminationDate) {

    public static Employee hired(EmployeeDetails details, LocalDate hireDate) {
        return of(null, details, hireDate, null);
    }

    /** @param terminationDate the last day, or null if the person is staying */
    public Employee updated(EmployeeDetails details, LocalDate terminationDate) {
        return of(id, details, hireDate, terminationDate);
    }

    /** Used by Spring Data to return the generated id. */
    public Employee withId(Long id) {
        return new Employee(id, employeeCode, fullName, email, countryCode,
                department, jobTitle, level, hireDate, terminationDate);
    }

    public EmploymentPeriod employment() {
        return new EmploymentPeriod(hireDate, terminationDate);
    }

    private static Employee of(Long id, EmployeeDetails details, LocalDate hireDate, LocalDate terminationDate) {
        return new Employee(id, details.employeeCode(), details.fullName(), details.email(), details.countryCode(),
                details.department(), details.jobTitle(), details.level(), hireDate, terminationDate);
    }
}
