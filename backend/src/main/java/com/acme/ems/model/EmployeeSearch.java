package com.acme.ems.model;

import com.acme.ems.enums.EmployeeSort;
import com.acme.ems.exception.FieldException;

/** Directory filters; a null or blank filter matches everyone. */
public record EmployeeSearch(
        String search, String country, String department, String level, Boolean active,
        EmployeeSort sort, boolean descending, int page, int size) {

    private static final int MAX_SIZE = 100;

    public EmployeeSearch {
        if (page < 0 || size < 1 || size > MAX_SIZE) {
            throw new FieldException("page", "Page starts at 0 and size must be 1 to " + MAX_SIZE + ".");
        }
    }

    /** For reading everyone who matches, where pages do not apply. */
    public static EmployeeSearch unpaged(
            String search, String country, String department, String level, Boolean active,
            EmployeeSort sort, boolean descending) {
        return new EmployeeSearch(search, country, department, level, active, sort, descending, 0, MAX_SIZE);
    }

    public long offset() {
        return (long) page * size;
    }
}
