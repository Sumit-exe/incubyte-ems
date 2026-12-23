package com.acme.ems.model;

/** What happened in the last twelve months. */
public record YearActivity(long joined, long departed, long raises) {
}
