package com.acme.ems.employee;

import com.acme.ems.common.FieldException;
import com.acme.ems.common.NotFoundException;
import com.acme.ems.reference.ReferenceData;
import com.acme.ems.salary.SalaryChange;
import com.acme.ems.salary.SalaryHistory;
import com.acme.ems.salary.SalaryRecord;
import com.acme.ems.salary.SalaryRecordRepository;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class EmployeeService {

    private final EmployeeRepository employees;
    private final SalaryRecordRepository salaries;

    EmployeeService(EmployeeRepository employees, SalaryRecordRepository salaries) {
        this.employees = employees;
        this.salaries = salaries;
    }

    /** Nobody exists without a salary: both are saved, or neither. */
    @Transactional
    Long hire(EmployeeDetails details, SalaryChange startingSalary, String changedBy) {
        check(details, null);
        Employee employee = employees.save(new Employee(details, startingSalary.effectiveDate()));
        addSalary(employee, startingSalary, changedBy);
        return employee.getId();
    }

    /** @param terminationDate the last day, or null if the person is staying */
    @Transactional
    void update(Long id, EmployeeDetails details, LocalDate terminationDate) {
        Employee employee = findForUpdate(id);
        check(details, id);
        checkTerminationDate(employee, terminationDate);
        employee.update(details);
        employee.setTerminationDate(terminationDate);
    }

    @Transactional
    void changeSalary(Long id, SalaryChange change, String changedBy) {
        addSalary(findForUpdate(id), change, changedBy);
    }

    @Transactional(readOnly = true)
    SalaryHistory salaryHistory(Long id) {
        if (!employees.existsById(id)) {
            throw notFound();
        }
        return history(id);
    }

    private void addSalary(Employee employee, SalaryChange change, String changedBy) {
        if (!ReferenceData.ALL.currencies().contains(change.currency())) {
            throw new FieldException("currency", "Choose a currency from the list.");
        }
        history(employee.getId()).checkCanAdd(change, employee.employment());
        salaries.save(new SalaryRecord(employee.getId(), change, changedBy));
    }

    private void check(EmployeeDetails details, Long exceptId) {
        if (!ReferenceData.ALL.hasCountry(details.countryCode())) {
            throw new FieldException("countryCode", "Choose a country from the list.");
        }
        if (!ReferenceData.ALL.departments().contains(details.department())) {
            throw new FieldException("department", "Choose a department from the list.");
        }
        if (!ReferenceData.ALL.levels().contains(details.level())) {
            throw new FieldException("level", "Choose a level from the list.");
        }
        if (employees.isCodeTaken(details.employeeCode().strip(), exceptId)) {
            throw new FieldException("employeeCode", "Another employee already has this code.");
        }
        if (employees.isEmailTaken(details.email().strip(), exceptId)) {
            throw new FieldException("email", "Another employee already has this email.");
        }
    }

    private void checkTerminationDate(Employee employee, LocalDate terminationDate) {
        if (terminationDate == null) {
            return;
        }
        if (terminationDate.isBefore(employee.getHireDate())) {
            throw new FieldException("terminationDate", "The last day cannot be before the hire date.");
        }
        LocalDate lastChange = history(employee.getId()).newestFirst().getFirst().getEffectiveDate();
        if (terminationDate.isBefore(lastChange)) {
            throw new FieldException(
                    "terminationDate", "There is a salary change on " + lastChange + ", after this date.");
        }
    }

    private SalaryHistory history(Long employeeId) {
        return new SalaryHistory(salaries.findByEmployeeId(employeeId));
    }

    private Employee findForUpdate(Long id) {
        return employees.findForUpdate(id).orElseThrow(EmployeeService::notFound);
    }

    static NotFoundException notFound() {
        return new NotFoundException("This employee does not exist.");
    }
}
