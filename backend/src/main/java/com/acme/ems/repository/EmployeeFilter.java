package com.acme.ems.repository;

import com.acme.ems.model.EmployeeSearch;
import com.acme.ems.util.LikePattern;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Builds the WHERE clause of a directory search. Values are always bound, never put in the SQL. */
final class EmployeeFilter {

    private final List<String> conditions = new ArrayList<>();
    private final Map<String, Object> params = new HashMap<>();

    static EmployeeFilter of(EmployeeSearch search, LocalDate today) {
        return new EmployeeFilter()
                .containsText(search.search())
                .equalTo("country_code", search.country())
                .equalTo("department", search.department())
                .equalTo("level", search.level())
                .active(search.active(), today);
    }

    /** Empty when everyone matches. */
    String whereClause() {
        return conditions.isEmpty() ? "" : "WHERE " + String.join(" AND ", conditions);
    }

    Map<String, Object> params() {
        return Map.copyOf(params);
    }

    private EmployeeFilter containsText(String term) {
        if (hasText(term)) {
            conditions.add("(full_name ILIKE :term OR email ILIKE :term OR employee_code ILIKE :term)");
            params.put("term", LikePattern.containing(term));
        }
        return this;
    }

    /** @param column one of this class's own constants, never request input */
    private EmployeeFilter equalTo(String column, String value) {
        if (hasText(value)) {
            conditions.add(column + " = :" + column);
            params.put(column, value);
        }
        return this;
    }

    private EmployeeFilter active(Boolean active, LocalDate today) {
        if (active != null) {
            conditions.add(active
                    ? "(termination_date IS NULL OR termination_date >= :asOf)"
                    : "termination_date < :asOf");
            params.put("asOf", today);
        }
        return this;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
