package com.acme.ems.dto.response;

import java.math.BigDecimal;

/**
 * Someone paid far from the people doing the same job.
 *
 * @param peerMedian in this person's own currency, so the two amounts can be compared
 * @param peers how many people the median covers, this person included
 * @param differencePercent negative when paid less than the median
 */
public record PayOutlierResponse(
        Long employeeId, String employeeCode, String fullName, String countryCode, String department,
        String jobTitle, String level, BigDecimal annualAmount, String currency,
        BigDecimal peerMedian, long peers, BigDecimal differencePercent) {
}
