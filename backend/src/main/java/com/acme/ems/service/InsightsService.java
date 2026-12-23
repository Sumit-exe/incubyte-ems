package com.acme.ems.service;

import com.acme.ems.dto.response.InsightsSummaryResponse;
import com.acme.ems.dto.response.PageResponse;
import com.acme.ems.dto.response.PayOutlierResponse;
import com.acme.ems.dto.response.RolePayResponse;
import com.acme.ems.dto.response.UnchangedPayResponse;
import com.acme.ems.enums.PeerPosition;
import com.acme.ems.model.AttentionSearch;
import java.util.List;
import reactor.core.publisher.Mono;

public interface InsightsService {

    Mono<InsightsSummaryResponse> summary();

    /** Typical pay for every job title and level in a country. */
    Mono<List<RolePayResponse>> roles(String country);

    /** People paid far from the median of those doing the same job. */
    Mono<PageResponse<PayOutlierResponse>> outliers(AttentionSearch search, PeerPosition position);

    /** People whose pay has not changed for a long time. */
    Mono<PageResponse<UnchangedPayResponse>> unchanged(AttentionSearch search);
}
