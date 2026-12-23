package com.acme.ems.dto.request;

import com.acme.ems.enums.SalaryReason;
import com.acme.ems.model.EmployeeDetails;
import com.acme.ems.model.SalaryChange;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record HireEmployeeRequest(
        @NotBlank(message = "Enter an employee code.") @Size(max = 20, message = "Use at most 20 characters.")
        String employeeCode,
        @NotBlank(message = "Enter a name.") @Size(max = 200, message = "Use at most 200 characters.")
        String fullName,
        @NotBlank(message = "Enter an email.") @Email(message = "Enter a valid email address.")
        @Size(max = 254, message = "This email is too long.")
        String email,
        @NotBlank(message = "Choose a country.") String countryCode,
        @NotBlank(message = "Choose a department.") String department,
        @NotBlank(message = "Enter a job title.") @Size(max = 100, message = "Use at most 100 characters.")
        String jobTitle,
        @NotBlank(message = "Choose a level.") String level,
        @NotNull(message = "Enter the hire date.") LocalDate hireDate,
        @NotNull(message = "Enter the salary.")
        @Digits(integer = 12, fraction = 2, message = "Enter an amount with at most two decimal places.")
        BigDecimal annualAmount,
        @NotBlank(message = "Choose a currency.") String currency) {

    public EmployeeDetails toDetails() {
        return new EmployeeDetails(employeeCode, fullName, email, countryCode, department, jobTitle, level);
    }

    public SalaryChange toStartingSalary() {
        return new SalaryChange(annualAmount, currency, hireDate, SalaryReason.HIRE);
    }
}
