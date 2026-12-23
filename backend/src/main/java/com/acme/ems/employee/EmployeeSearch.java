package com.acme.ems.employee;

import com.acme.ems.common.FieldException;
import java.util.Map;

/** Directory filters; a null or blank filter matches everyone. */
record EmployeeSearch(
        String search, String country, String department, String level, Boolean active,
        String sort, boolean descending, int page, int size) {

    private static final int MAX_SIZE = 100;

    /** Maps what callers may sort by to SQL, so request text never reaches the query. */
    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "name", "e.full_name",
            "code", "e.employee_code",
            "department", "e.department",
            "hireDate", "e.hire_date");

    EmployeeSearch {
        if (!SORT_COLUMNS.containsKey(sort)) {
            throw new FieldException("sort", "Sort by one of " + SORT_COLUMNS.keySet().stream().sorted().toList());
        }
        if (page < 0 || size < 1 || size > MAX_SIZE) {
            throw new FieldException("page", "Page starts at 0 and size must be 1 to " + MAX_SIZE + ".");
        }
    }

    String orderBy() {
        String direction = descending ? " DESC" : " ASC";
        return SORT_COLUMNS.get(sort) + direction + ", e.id" + direction;
    }

    long offset() {
        return (long) page * size;
    }
}
