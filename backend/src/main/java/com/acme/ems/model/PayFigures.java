package com.acme.ems.model;

import java.math.BigDecimal;

/**
 * Pay of one group of active employees, in US dollars.
 *
 * @param name country code, department or level; null for the whole organization
 */
public record PayFigures(
        Scope scope, String name, long employees, BigDecimal payrollUsd,
        BigDecimal minUsd, BigDecimal medianUsd, BigDecimal maxUsd) {

    public enum Scope {
        ORGANIZATION,
        COUNTRY,
        DEPARTMENT,
        LEVEL
    }
}
