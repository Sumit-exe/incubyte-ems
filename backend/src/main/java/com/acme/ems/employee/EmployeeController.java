package com.acme.ems.employee;

import com.acme.ems.salary.SalaryChange;
import com.acme.ems.salary.SalaryHistory;
import com.acme.ems.salary.SalaryReason;
import com.acme.ems.salary.SalaryRecord;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employees")
class EmployeeController {

    /** The fields shared by adding and editing. */
    private interface DetailsRequest {
        String employeeCode();

        String fullName();

        String email();

        String countryCode();

        String department();

        String jobTitle();

        String level();

        default EmployeeDetails details() {
            return new EmployeeDetails(
                    employeeCode(), fullName(), email(), countryCode(), department(), jobTitle(), level());
        }
    }

    record HireRequest(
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
            @NotBlank(message = "Choose a currency.") String currency) implements DetailsRequest {
    }

    record UpdateRequest(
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
            LocalDate terminationDate) implements DetailsRequest {
    }

    record SalaryRequest(
            @NotNull(message = "Enter the salary.")
            @Digits(integer = 12, fraction = 2, message = "Enter an amount with at most two decimal places.")
            BigDecimal annualAmount,
            @NotBlank(message = "Choose a currency.") String currency,
            @NotNull(message = "Enter the date it takes effect.") LocalDate effectiveDate,
            @NotNull(message = "Choose a reason.") SalaryReason reason) {
    }

    record SalaryView(
            Long id, BigDecimal annualAmount, String currency, LocalDate effectiveDate,
            SalaryReason reason, SalaryHistory.State state, String createdBy, Instant createdAt) {
    }

    private final EmployeeService employees;
    private final EmployeeDirectory directory;
    private final Clock clock;

    EmployeeController(EmployeeService employees, EmployeeDirectory directory, Clock clock) {
        this.employees = employees;
        this.directory = directory;
        this.clock = clock;
    }

    @GetMapping
    EmployeeDirectory.Page search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "false") boolean descending,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return directory.search(new EmployeeSearch(
                search, country, department, level, active, sort, descending, page, size));
    }

    @GetMapping("/{id}")
    EmployeeView get(@PathVariable Long id) {
        return directory.find(id).orElseThrow(EmployeeService::notFound);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    EmployeeView hire(@Valid @RequestBody HireRequest request, Authentication user) {
        SalaryChange startingSalary = new SalaryChange(
                request.annualAmount(), request.currency(), request.hireDate(), SalaryReason.HIRE);
        return get(employees.hire(request.details(), startingSalary, user.getName()));
    }

    @PutMapping("/{id}")
    EmployeeView update(@PathVariable Long id, @Valid @RequestBody UpdateRequest request) {
        employees.update(id, request.details(), request.terminationDate());
        return get(id);
    }

    @GetMapping("/{id}/salaries")
    List<SalaryView> salaries(@PathVariable Long id) {
        SalaryHistory history = employees.salaryHistory(id);
        LocalDate today = LocalDate.now(clock);
        return history.newestFirst().stream().map(entry -> view(entry, history.stateOf(entry, today))).toList();
    }

    @PostMapping("/{id}/salaries")
    @ResponseStatus(HttpStatus.CREATED)
    List<SalaryView> changeSalary(
            @PathVariable Long id, @Valid @RequestBody SalaryRequest request, Authentication user) {
        SalaryChange change = new SalaryChange(
                request.annualAmount(), request.currency(), request.effectiveDate(), request.reason());
        employees.changeSalary(id, change, user.getName());
        return salaries(id);
    }

    private static SalaryView view(SalaryRecord entry, SalaryHistory.State state) {
        return new SalaryView(
                entry.getId(), entry.getAnnualAmount(), entry.getCurrency(), entry.getEffectiveDate(),
                entry.getReason(), state, entry.getCreatedBy(), entry.getCreatedAt());
    }
}
