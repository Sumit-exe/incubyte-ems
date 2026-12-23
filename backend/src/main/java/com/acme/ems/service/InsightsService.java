package com.acme.ems.service;

import com.acme.ems.dto.response.InsightsSummaryResponse;
import reactor.core.publisher.Mono;

public interface InsightsService {

    Mono<InsightsSummaryResponse> summary();
}
