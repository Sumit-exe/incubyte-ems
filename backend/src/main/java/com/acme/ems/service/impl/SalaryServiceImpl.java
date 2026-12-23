package com.acme.ems.service.impl;

import com.acme.ems.dto.request.SalaryChangeRequest;
import com.acme.ems.dto.response.SalaryResponse;
import com.acme.ems.entity.Employee;
import com.acme.ems.entity.SalaryRecord;
import com.acme.ems.exception.NotFoundException;
import com.acme.ems.model.SalaryChange;
import com.acme.ems.model.SalaryHistory;
import com.acme.ems.repository.EmployeeRepository;
import com.acme.ems.repository.SalaryRecordRepository;
import com.acme.ems.service.SalaryService;
import com.acme.ems.service.rule.SalaryRules;
import com.acme.ems.util.Timestamps;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Service
class SalaryServiceImpl implements SalaryService {

    private final EmployeeRepository employees;
    private final SalaryRecordRepository salaries;
    private final SalaryRules rules;
    private final Clock clock;

    SalaryServiceImpl(
            EmployeeRepository employees, SalaryRecordRepository salaries, SalaryRules rules, Clock clock) {
        this.employees = employees;
        this.salaries = salaries;
        this.rules = rules;
        this.clock = clock;
    }

    /** Everyone has a starting salary, so an empty history means there is no such employee. */
    @Override
    public Mono<List<SalaryResponse>> history(Long employeeId) {
        return load(employeeId)
                .filter(history -> !history.isEmpty())
                .switchIfEmpty(Mono.error(NotFoundException::employee))
                .map(this::toResponse);
    }

    @Override
    @Transactional
    public Mono<List<SalaryResponse>> change(Long employeeId, SalaryChangeRequest request, String changedBy) {
        return employees.findForUpdate(employeeId)
                .switchIfEmpty(Mono.error(NotFoundException::employee))
                .flatMap(employee -> load(employeeId)
                        .flatMap(history -> add(request.toChange(), history, employee, changedBy)))
                .map(this::toResponse);
    }

    private Mono<SalaryHistory> add(
            SalaryChange change, SalaryHistory history, Employee employee, String changedBy) {
        rules.check(change, history, employee.employment());
        return salaries.save(SalaryRecord.of(employee.id(), change, changedBy, Timestamps.now(clock)))
                .map(history::with);
    }

    private Mono<SalaryHistory> load(Long employeeId) {
        return salaries.findByEmployeeId(employeeId).collectList().map(SalaryHistory::new);
    }

    private List<SalaryResponse> toResponse(SalaryHistory history) {
        return SalaryResponse.listFrom(history, LocalDate.now(clock));
    }
}
