package com.acme.ems.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Yearly payroll as it stood on one day, in US dollars at today's fixed rates. */
public record PayrollPoint(LocalDate date, long employees, BigDecimal payrollUsd) {
}
