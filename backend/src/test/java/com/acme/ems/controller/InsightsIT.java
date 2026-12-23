package com.acme.ems.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.ems.support.ApiTest;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.Test;

class InsightsIT extends ApiTest {

    @Test
    void summarizesCurrentPayOfActiveEmployeesInDollars() {
        long a = employee("A", "US", "Sales", "NULL");
        salary(a, 90_000, "USD", "2023-01-01");
        salary(a, 100_000, "USD", "2024-01-01");
        salary(a, 500_000, "USD", "2999-01-01"); // scheduled, so not counted yet
        long b = employee("B", "DE", "Sales", "NULL");
        salary(b, 100_000, "EUR", "2023-01-01"); // 110,000 USD
        long c = employee("C", "US", "Finance", "NULL");
        salary(c, 60_000, "USD", "2023-01-01");
        long left = employee("D", "US", "Finance", "DATE '2024-01-31'");
        salary(left, 900_000, "USD", "2023-01-01");

        String summary = bodyOf(get(adminToken(), "/api/insights/summary").expectStatus().isOk());

        assertThat(number(summary, "$.totals.employees")).isEqualTo(3);
        assertThat(number(summary, "$.totals.payrollUsd")).isEqualTo(270_000);
        assertThat(number(summary, "$.totals.medianUsd")).isEqualTo(100_000);
        assertThat(JsonPath.<String>read(summary, "$.ratesAsOf")).isEqualTo("2026-01-01");
        assertThat(JsonPath.<List<String>>read(summary, "$.byCountry[*].name")).containsExactly("US", "DE");
        assertThat(number(summary, "$.byCountry[0].payrollUsd")).isEqualTo(160_000);
        assertThat(JsonPath.<List<String>>read(summary, "$.byDepartment[*].name"))
                .containsExactly("Sales", "Finance");
        assertThat(number(summary, "$.byDepartment[0].medianUsd")).isEqualTo(105_000);
        assertThat(JsonPath.<List<String>>read(summary, "$.recentChanges[*].fullName"))
                .containsExactly("D", "C", "B", "A", "A", "A");
    }

    @Test
    void worksBeforeAnyoneHasBeenAdded() {
        get(adminToken(), "/api/insights/summary").expectStatus().isOk().expectBody()
                .jsonPath("$.totals.employees").isEqualTo(0)
                .jsonPath("$.totals.payrollUsd").isEqualTo(0)
                .jsonPath("$.totals.medianUsd").isEmpty()
                .jsonPath("$.byCountry").isEmpty()
                .jsonPath("$.recentChanges").isEmpty();
    }

    private static double number(String json, String path) {
        return JsonPath.<Number>read(json, path).doubleValue();
    }

    private long employee(String code, String country, String department, String lastDay) {
        return database.sql("""
                        INSERT INTO employee (employee_code, full_name, email, country_code, department,
                                              job_title, level, hire_date, termination_date)
                        VALUES ('%1$s', '%1$s', '%1$s', '%2$s', '%3$s', 'Analyst', 'L2', DATE '2023-01-01', %4$s)
                        RETURNING id
                        """.formatted(code, country, department, lastDay))
                .mapValue(Long.class).one().block();
    }

    private void salary(long employeeId, int amount, String currency, String date) {
        execute("""
                INSERT INTO salary_record (employee_id, annual_amount, currency, effective_date, reason)
                VALUES (%d, %d, '%s', DATE '%s', 'MERIT')
                """.formatted(employeeId, amount, currency, date));
    }
}
