package com.acme.ems.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.ems.support.ApiTest;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.ZoneOffset;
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
        assertThat(number(summary, "$.byDepartment[0].minUsd")).isEqualTo(100_000);
        assertThat(number(summary, "$.byDepartment[0].maxUsd")).isEqualTo(110_000);
        assertThat(JsonPath.<List<String>>read(summary, "$.recentChanges[*].fullName"))
                .containsExactly("A", "D", "C", "B", "A");
    }

    @Test
    void showsHowPayrollAndPeopleChangedOverTheLastYear() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        long a = employee("A", "US", "Sales", "NULL");
        salary(a, 100_000, "USD", "2023-01-01");
        salary(a, 900_000, "USD", today.minusMonths(6).toString());
        salary(a, 110_000, "USD", today.minusMonths(6).toString()); // corrects the line above
        long left = employee("B", "US", "Sales", "DATE '" + today.minusMonths(3) + "'");
        salary(left, 50_000, "USD", "2023-01-01");
        long joined = employee("C", "US", "Sales", "NULL");
        salary(joined, 70_000, "USD", today.toString());
        execute("UPDATE employee SET hire_date = DATE '%s' WHERE id = %d".formatted(today, joined));

        String summary = bodyOf(get(adminToken(), "/api/insights/summary").expectStatus().isOk());

        assertThat(JsonPath.<List<String>>read(summary, "$.history[*].date"))
                .hasSize(13).startsWith(today.minusMonths(12).toString()).endsWith(today.toString());
        assertThat(number(summary, "$.history[0].payrollUsd")).isEqualTo(150_000);
        assertThat(number(summary, "$.history[6].payrollUsd")).isEqualTo(160_000);
        assertThat(number(summary, "$.history[9].employees")).isEqualTo(2); // the last day still counts
        assertThat(number(summary, "$.history[10].payrollUsd")).isEqualTo(110_000);
        assertThat(number(summary, "$.history[12].payrollUsd")).isEqualTo(180_000)
                .isEqualTo(number(summary, "$.totals.payrollUsd"));
        assertThat(number(summary, "$.lastYear.joined")).isEqualTo(1);
        assertThat(number(summary, "$.lastYear.departed")).isEqualTo(1);
        assertThat(number(summary, "$.byLevel[0].employees")).isEqualTo(2);
    }

    @Test
    void showsPayrollForAChosenPeriod() {
        long a = employee("A", "US", "Sales", "NULL");
        salary(a, 100_000, "USD", "2023-01-01");
        salary(a, 120_000, "USD", "2024-03-10");
        String token = adminToken();

        String payroll = bodyOf(get(token, "/api/insights/payroll?from=2024-01-15&to=2025-01-15").expectStatus().isOk());

        assertThat(JsonPath.<List<String>>read(payroll, "$[*].date"))
                .hasSize(13).startsWith("2024-01-15", "2024-02-15").endsWith("2025-01-15");
        assertThat(number(payroll, "$[1].payrollUsd")).isEqualTo(100_000);
        assertThat(number(payroll, "$[2].payrollUsd")).isEqualTo(120_000);
        get(token, "/api/insights/payroll?from=2024-01-15&to=2999-01-15").expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors.to").exists();
        get(token, "/api/insights/payroll?from=yesterday").expectStatus().isBadRequest();
    }

    @Test
    void worksBeforeAnyoneHasBeenAdded() {
        get(adminToken(), "/api/insights/summary").expectStatus().isOk().expectBody()
                .jsonPath("$.totals.employees").isEqualTo(0)
                .jsonPath("$.totals.payrollUsd").isEqualTo(0)
                .jsonPath("$.totals.medianUsd").isEmpty()
                .jsonPath("$.byCountry").isEmpty()
                .jsonPath("$.history.length()").isEqualTo(13)
                .jsonPath("$.lastYear.raises").isEqualTo(0)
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
