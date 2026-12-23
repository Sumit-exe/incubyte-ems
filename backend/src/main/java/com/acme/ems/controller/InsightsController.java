package com.acme.ems.controller;

import com.acme.ems.dto.response.InsightsSummaryResponse;
import com.acme.ems.service.InsightsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/insights")
class InsightsController {

    private final InsightsService insights;

    InsightsController(InsightsService insights) {
        this.insights = insights;
    }

    @GetMapping("/summary")
    Mono<InsightsSummaryResponse> summary() {
        return insights.summary();
    }
}
