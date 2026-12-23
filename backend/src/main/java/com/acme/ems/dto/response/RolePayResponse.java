package com.acme.ems.dto.response;

import java.math.BigDecimal;

/** Pay today for one job title and level in one country, in the currency most of them are paid in. */
public record RolePayResponse(
        String jobTitle, String level, long employees, String currency,
        BigDecimal minimum, BigDecimal median, BigDecimal maximum) {
}
