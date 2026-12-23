package com.acme.ems.enums;

/** How a salary entry relates to today. */
public enum SalaryState {
    CURRENT,
    /** Takes effect after today. */
    SCHEDULED,
    /** Corrected by a later entry on the same date. */
    REPLACED,
    PAST
}
