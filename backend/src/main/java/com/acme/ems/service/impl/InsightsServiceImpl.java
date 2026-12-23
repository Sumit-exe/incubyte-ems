package com.acme.ems.service.impl;

import com.acme.ems.dto.response.InsightsSummaryResponse;
import com.acme.ems.repository.InsightsRepository;
import com.acme.ems.service.InsightsService;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
class InsightsServiceImpl implements InsightsService {

    private static final int RECENT_CHANGES = 6;

    private final InsightsRepository insights;
    private final Clock clock;

    InsightsServiceImpl(InsightsRepository insights, Clock clock) {
        this.insights = insights;
        this.clock = clock;
    }

    /** The queries do not depend on each other, so they run at the same time. */
    @Override
    public Mono<InsightsSummaryResponse> summary() {
        LocalDate today = LocalDate.now(clock);
        return Mono.zip(
                        insights.findPayFigures(today).collectList(),
                        insights.findExchangeRateDate(),
                        insights.findPayrollHistory(today).collectList(),
                        insights.findYearActivity(today),
                        insights.findRecentChanges(today, RECENT_CHANGES).collectList())
                .map(results -> InsightsSummaryResponse.from(
                        results.getT1(), results.getT2(), results.getT3(), results.getT4(), results.getT5()));
    }
}
