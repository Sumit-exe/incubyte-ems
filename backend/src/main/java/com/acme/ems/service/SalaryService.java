package com.acme.ems.service;

import com.acme.ems.dto.request.SalaryChangeRequest;
import com.acme.ems.dto.response.SalaryResponse;
import java.util.List;
import reactor.core.publisher.Mono;

/** Both methods return the whole history, newest first. */
public interface SalaryService {

    Mono<List<SalaryResponse>> history(Long employeeId);

    Mono<List<SalaryResponse>> change(Long employeeId, SalaryChangeRequest request, String changedBy);
}
