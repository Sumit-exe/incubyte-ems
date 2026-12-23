package com.acme.ems.controller;

import com.acme.ems.dto.request.SalaryChangeRequest;
import com.acme.ems.dto.response.SalaryResponse;
import com.acme.ems.service.SalaryService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/employees/{employeeId}/salaries")
class SalaryController {

    private final SalaryService salaries;

    SalaryController(SalaryService salaries) {
        this.salaries = salaries;
    }

    @GetMapping
    Mono<List<SalaryResponse>> history(@PathVariable Long employeeId) {
        return salaries.history(employeeId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Mono<List<SalaryResponse>> change(
            @PathVariable Long employeeId, @Valid @RequestBody SalaryChangeRequest request, Principal user) {
        return salaries.change(employeeId, request, user.getName());
    }
}
