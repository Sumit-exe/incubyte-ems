package com.acme.ems.controller;

import com.acme.ems.dto.request.HireEmployeeRequest;
import com.acme.ems.dto.request.UpdateEmployeeRequest;
import com.acme.ems.dto.response.EmployeeResponse;
import com.acme.ems.dto.response.PageResponse;
import com.acme.ems.enums.EmployeeSort;
import com.acme.ems.model.EmployeeSearch;
import com.acme.ems.service.EmployeeService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/employees")
class EmployeeController {

    private static final String EXCEL = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final EmployeeService employees;

    EmployeeController(EmployeeService employees) {
        this.employees = employees;
    }

    @GetMapping
    Mono<PageResponse<EmployeeResponse>> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "false") boolean descending,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return employees.search(new EmployeeSearch(search, country, department, level, active,
                EmployeeSort.fromRequest(sort), descending, page, size));
    }

    /** Takes the same filters and order as the search, but returns everyone who matches. */
    @GetMapping(path = "/export", produces = EXCEL)
    Mono<byte[]> export(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "false") boolean descending) {
        return employees.export(EmployeeSearch.unpaged(search, country, department, level, active,
                EmployeeSort.fromRequest(sort), descending));
    }

    @GetMapping("/{id}")
    Mono<EmployeeResponse> get(@PathVariable Long id) {
        return employees.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Mono<EmployeeResponse> hire(@Valid @RequestBody HireEmployeeRequest request, Principal user) {
        return employees.hire(request, user.getName());
    }

    @PutMapping("/{id}")
    Mono<EmployeeResponse> update(@PathVariable Long id, @Valid @RequestBody UpdateEmployeeRequest request) {
        return employees.update(id, request);
    }
}
