package com.acme.ems.model;

import com.acme.ems.exception.FieldException;

/** One page of an attention list; a null or blank filter matches everyone. */
public record AttentionSearch(String country, String department, int page, int size) {

    private static final int MAX_SIZE = 100;

    public AttentionSearch {
        if (page < 0 || size < 1 || size > MAX_SIZE) {
            throw new FieldException("page", "Page starts at 0 and size must be 1 to " + MAX_SIZE + ".");
        }
        country = blankToNull(country);
        department = blankToNull(department);
    }

    public long offset() {
        return (long) page * size;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
