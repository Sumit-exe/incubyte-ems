package com.acme.ems.controller;

import com.acme.ems.dto.response.InsightsSummaryResponse;
import com.acme.ems.dto.response.PageResponse;
import com.acme.ems.dto.response.PayOutlierResponse;
import com.acme.ems.dto.response.RolePayResponse;
import com.acme.ems.dto.response.UnchangedPayResponse;
import com.acme.ems.enums.PeerPosition;
import com.acme.ems.model.AttentionSearch;
import com.acme.ems.model.PayrollPoint;
import com.acme.ems.service.InsightsService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    @GetMapping("/payroll")
    Mono<List<PayrollPoint>> payroll(
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate to) {
        return insights.payroll(from, to);
    }

    @GetMapping("/roles")
    Mono<List<RolePayResponse>> roles(@RequestParam String country) {
        return insights.roles(country);
    }

    /** @param position leave out for people on either side of the median */
    @GetMapping("/outliers")
    Mono<PageResponse<PayOutlierResponse>> outliers(
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) PeerPosition position,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return insights.outliers(new AttentionSearch(country, department, page, size), position);
    }

    @GetMapping("/unchanged")
    Mono<PageResponse<UnchangedPayResponse>> unchanged(
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String department,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return insights.unchanged(new AttentionSearch(country, department, page, size));
    }
}
