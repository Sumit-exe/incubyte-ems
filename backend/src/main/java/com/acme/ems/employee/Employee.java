package com.acme.ems.employee;

import com.acme.ems.salary.EmploymentPeriod;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDate;

@Entity
class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String employeeCode;
    private String fullName;
    private String email;
    private String countryCode;
    private String department;
    private String jobTitle;
    private String level;
    private LocalDate hireDate;
    private LocalDate terminationDate;

    protected Employee() {
        // for JPA
    }

    Employee(EmployeeDetails details, LocalDate hireDate) {
        this.hireDate = hireDate;
        update(details);
    }

    final void update(EmployeeDetails details) {
        this.employeeCode = details.employeeCode().strip();
        this.fullName = details.fullName().strip();
        this.email = details.email().strip();
        this.countryCode = details.countryCode();
        this.department = details.department();
        this.jobTitle = details.jobTitle().strip();
        this.level = details.level();
    }

    void setTerminationDate(LocalDate terminationDate) {
        this.terminationDate = terminationDate;
    }

    EmploymentPeriod employment() {
        return new EmploymentPeriod(hireDate, terminationDate);
    }

    Long getId() {
        return id;
    }

    LocalDate getHireDate() {
        return hireDate;
    }
}
