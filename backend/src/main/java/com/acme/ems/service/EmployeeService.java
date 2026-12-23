package com.acme.ems.service;

import com.acme.ems.dto.request.HireEmployeeRequest;
import com.acme.ems.dto.request.UpdateEmployeeRequest;
import com.acme.ems.dto.response.EmployeeResponse;
import com.acme.ems.dto.response.PageResponse;
import com.acme.ems.model.EmployeeSearch;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface EmployeeService {

    Mono<PageResponse<EmployeeResponse>> search(EmployeeSearch search);

    /** Everyone who matches, as a CSV file in parts. */
    Flux<String> export(EmployeeSearch search);

    Mono<EmployeeResponse> get(Long id);

    /** Nobody exists without a salary: both are saved, or neither. */
    Mono<EmployeeResponse> hire(HireEmployeeRequest request, String changedBy);

    Mono<EmployeeResponse> update(Long id, UpdateEmployeeRequest request);
}
