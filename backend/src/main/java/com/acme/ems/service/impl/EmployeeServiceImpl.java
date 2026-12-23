package com.acme.ems.service.impl;

import com.acme.ems.dto.request.HireEmployeeRequest;
import com.acme.ems.dto.request.UpdateEmployeeRequest;
import com.acme.ems.dto.response.EmployeeCsv;
import com.acme.ems.dto.response.EmployeeResponse;
import com.acme.ems.dto.response.PageResponse;
import com.acme.ems.entity.Employee;
import com.acme.ems.entity.SalaryRecord;
import com.acme.ems.exception.FieldException;
import com.acme.ems.exception.NotFoundException;
import com.acme.ems.model.EmployeeDetails;
import com.acme.ems.model.EmployeeSearch;
import com.acme.ems.model.SalaryChange;
import com.acme.ems.model.SalaryHistory;
import com.acme.ems.repository.EmployeeDirectoryRepository;
import com.acme.ems.repository.EmployeeRepository;
import com.acme.ems.repository.SalaryRecordRepository;
import com.acme.ems.service.EmployeeService;
import com.acme.ems.service.rule.SalaryRules;
import com.acme.ems.util.Timestamps;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
class EmployeeServiceImpl implements EmployeeService {

    /** Sending each exported line on its own is slow; holding all of them would take memory. */
    private static final int LINES_PER_WRITE = 500;

    private final EmployeeRepository employees;
    private final EmployeeDirectoryRepository directory;
    private final SalaryRecordRepository salaries;
    private final EmployeeDetailsValidator detailsValidator;
    private final SalaryRules salaryRules;
    private final Clock clock;

    EmployeeServiceImpl(
            EmployeeRepository employees, EmployeeDirectoryRepository directory, SalaryRecordRepository salaries,
            EmployeeDetailsValidator detailsValidator, SalaryRules salaryRules, Clock clock) {
        this.employees = employees;
        this.directory = directory;
        this.salaries = salaries;
        this.detailsValidator = detailsValidator;
        this.salaryRules = salaryRules;
        this.clock = clock;
    }

    @Override
    public Mono<PageResponse<EmployeeResponse>> search(EmployeeSearch search) {
        return directory.search(search, LocalDate.now(clock));
    }

    @Override
    public Flux<String> export(EmployeeSearch search) {
        return directory.findAll(search, LocalDate.now(clock))
                .map(EmployeeCsv::line)
                .startWith(EmployeeCsv.HEADER)
                .buffer(LINES_PER_WRITE)
                .map(lines -> String.join("", lines));
    }

    @Override
    public Mono<EmployeeResponse> get(Long id) {
        return directory.findById(id, LocalDate.now(clock))
                .switchIfEmpty(Mono.error(NotFoundException::employee));
    }

    @Override
    @Transactional
    public Mono<EmployeeResponse> hire(HireEmployeeRequest request, String changedBy) {
        EmployeeDetails details = request.toDetails();
        SalaryChange startingSalary = request.toStartingSalary();
        Employee hired = Employee.hired(details, startingSalary.effectiveDate());
        return detailsValidator.validate(details, null)
                .then(Mono.fromRunnable(() -> salaryRules.check(
                        startingSalary, new SalaryHistory(List.of()), hired.employment())))
                .then(Mono.defer(() -> employees.save(hired)))
                .flatMap(saved -> salaries
                        .save(SalaryRecord.of(saved.id(), startingSalary, changedBy, Timestamps.now(clock)))
                        .then(Mono.defer(() -> get(saved.id()))));
    }

    @Override
    @Transactional
    public Mono<EmployeeResponse> update(Long id, UpdateEmployeeRequest request) {
        EmployeeDetails details = request.toDetails();
        return employees.findForUpdate(id)
                .switchIfEmpty(Mono.error(NotFoundException::employee))
                .flatMap(employee -> detailsValidator.validate(details, id)
                        .then(Mono.defer(() -> checkLastDay(employee, request.terminationDate())))
                        .then(Mono.defer(() -> employees.save(
                                employee.updated(details, request.terminationDate())))))
                .then(Mono.defer(() -> get(id)));
    }

    private Mono<Void> checkLastDay(Employee employee, LocalDate lastDay) {
        if (lastDay == null) {
            return Mono.empty();
        }
        if (lastDay.isBefore(employee.hireDate())) {
            return Mono.error(new FieldException("terminationDate", "The last day cannot be before the hire date."));
        }
        return salaries.findLatestEffectiveDate(employee.id())
                .filter(lastDay::isBefore)
                .flatMap(lastChange -> Mono.error(new FieldException(
                        "terminationDate", "There is a salary change on " + lastChange + ", after this date.")));
    }
}
