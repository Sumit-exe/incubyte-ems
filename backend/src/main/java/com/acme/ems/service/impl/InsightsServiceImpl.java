package com.acme.ems.service.impl;

import com.acme.ems.dto.response.InsightsSummaryResponse;
import com.acme.ems.dto.response.PageResponse;
import com.acme.ems.dto.response.PayOutlierResponse;
import com.acme.ems.dto.response.RolePayResponse;
import com.acme.ems.dto.response.UnchangedPayResponse;
import com.acme.ems.enums.PeerPosition;
import com.acme.ems.model.AttentionSearch;
import com.acme.ems.model.PayrollPeriod;
import com.acme.ems.model.PayrollPoint;
import com.acme.ems.repository.InsightsRepository;
import com.acme.ems.repository.PeerPayRepository;
import com.acme.ems.service.InsightsService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
class InsightsServiceImpl implements InsightsService {

    private static final int RECENT_CHANGES = 6;

    // What counts as worth a look. Changing one also means changing the text on the Insights page.
    private static final BigDecimal NORMAL_DIFFERENCE_PERCENT = BigDecimal.valueOf(20);
    private static final int FEWEST_PEERS = 5;
    private static final int LONG_UNCHANGED_MONTHS = 18;

    private final InsightsRepository insights;
    private final PeerPayRepository peerPay;
    private final Clock clock;

    InsightsServiceImpl(InsightsRepository insights, PeerPayRepository peerPay, Clock clock) {
        this.insights = insights;
        this.peerPay = peerPay;
        this.clock = clock;
    }

    /** The queries do not depend on each other, so they run at the same time. */
    @Override
    public Mono<InsightsSummaryResponse> summary() {
        LocalDate today = LocalDate.now(clock);
        return Mono.zip(
                        insights.findPayFigures(today).collectList(),
                        insights.findExchangeRateDate(),
                        insights.findPayrollHistory(PayrollPeriod.of(null, null, today).days()).collectList(),
                        insights.findYearActivity(today),
                        insights.findRecentChanges(today, RECENT_CHANGES).collectList())
                .map(results -> InsightsSummaryResponse.from(
                        results.getT1(), results.getT2(), results.getT3(), results.getT4(), results.getT5()));
    }

    @Override
    public Mono<List<PayrollPoint>> payroll(LocalDate from, LocalDate to) {
        PayrollPeriod period = PayrollPeriod.of(from, to, LocalDate.now(clock));
        return insights.findPayrollHistory(period.days()).collectList();
    }

    @Override
    public Mono<List<RolePayResponse>> roles(String country) {
        return peerPay.findRoles(country, LocalDate.now(clock)).collectList();
    }

    @Override
    public Mono<PageResponse<PayOutlierResponse>> outliers(AttentionSearch search, PeerPosition position) {
        return peerPay.findOutliers(
                search, position, NORMAL_DIFFERENCE_PERCENT, FEWEST_PEERS, LocalDate.now(clock));
    }

    @Override
    public Mono<PageResponse<UnchangedPayResponse>> unchanged(AttentionSearch search) {
        LocalDate today = LocalDate.now(clock);
        return peerPay.findUnchanged(search, today.minusMonths(LONG_UNCHANGED_MONTHS), today);
    }
}
