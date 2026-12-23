package com.acme.ems.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.ems.support.ApiTest;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PeerPayIT extends ApiTest {

    private final LocalDate today = LocalDate.now(ZoneOffset.UTC);
    private String token;

    @BeforeEach
    void signIn() {
        token = adminToken();
    }

    @Test
    void showsTypicalPayForEachRoleInTheCountrysCurrency() {
        hire("A", "IN", "L1", 1_000_000, "INR");
        hire("B", "IN", "L1", 1_200_000, "INR");
        hire("C", "IN", "L1", 1_700_000, "INR");
        hire("D", "IN", "L2", 2_000_000, "INR");
        hire("E", "US", "L1", 90_000, "USD");
        long left = hire("F", "IN", "L1", 9_000_000, "INR");
        execute("UPDATE employee SET termination_date = DATE '%s' WHERE id = %d".formatted(today.minusDays(1), left));

        String roles = bodyOf(get(token, "/api/insights/roles?country=IN").expectStatus().isOk());

        assertThat(JsonPath.<List<String>>read(roles, "$[*].level")).containsExactly("L1", "L2");
        assertThat(JsonPath.<String>read(roles, "$[0].currency")).isEqualTo("INR");
        assertThat(number(roles, "$[0].employees")).isEqualTo(3);
        assertThat(number(roles, "$[0].minimum")).isEqualTo(1_000_000);
        assertThat(number(roles, "$[0].median")).isEqualTo(1_200_000);
        assertThat(number(roles, "$[0].maximum")).isEqualTo(1_700_000);
    }

    @Test
    void listsPeopleMoreThan20PercentFromTheirPeers() {
        hire("M1", "US", "L1", 100_000, "USD");
        hire("M2", "US", "L1", 100_000, "USD");
        hire("M3", "US", "L1", 100_000, "USD");
        hire("EdgeHigh", "US", "L1", 120_000, "USD"); // exactly 20% is still normal
        hire("EdgeLow", "US", "L1", 80_000, "USD");
        hire("High", "US", "L1", 130_000, "USD");
        hire("Low", "US", "L1", 50_000, "EUR"); // 55,000 USD
        hire("Alone", "US", "L2", 900_000, "USD"); // nobody to compare with

        String all = bodyOf(get(token, "/api/insights/outliers").expectStatus().isOk());

        assertThat(JsonPath.<List<String>>read(all, "$.items[*].fullName")).containsExactly("Low", "High");
        assertThat(number(all, "$.total")).isEqualTo(2);
        assertThat(number(all, "$.items[0].differencePercent")).isEqualTo(-45);
        assertThat(number(all, "$.items[0].peerMedian")).isEqualTo(90_909.09); // in euros, like the salary
        assertThat(number(all, "$.items[0].peers")).isEqualTo(7);
        assertNames("/outliers?position=ABOVE", "High");
        assertNames("/outliers?position=BELOW&country=US&department=Sales", "Low");
        assertNames("/outliers?country=IN");
        String second = bodyOf(get(token, "/api/insights/outliers?size=1&page=1"));
        assertThat(JsonPath.<List<String>>read(second, "$.items[*].fullName")).containsExactly("High");
        assertThat(number(second, "$.total")).isEqualTo(2);
    }

    @Test
    void groupsOfFewerThanFiveAreNotJudged() {
        for (String name : List.of("A", "B", "C")) {
            hire(name, "US", "L1", 100_000, "USD");
        }
        hire("High", "US", "L1", 200_000, "USD");
        assertNames("/outliers");

        hire("E", "US", "L1", 100_000, "USD");
        assertNames("/outliers", "High");
    }

    @Test
    void listsPeopleWithNoChangeIn18Months() {
        hire("Longest", "US", "L1", 100_000, "USD");
        long edge = hire("Edge", "IN", "L1", 100_000, "INR");
        long recent = hire("Recent", "US", "L1", 100_000, "USD");
        long scheduled = hire("Scheduled", "US", "L1", 100_000, "USD");
        raise(edge, today.minusMonths(18));
        raise(recent, today.minusMonths(18).plusDays(1));
        raise(scheduled, today.minusYears(2));
        raise(scheduled, today.plusDays(1)); // has not happened yet

        assertNames("/unchanged", "Longest", "Scheduled", "Edge");
        assertNames("/unchanged?country=IN", "Edge");
        assertThat(JsonPath.<String>read(bodyOf(get(token, "/api/insights/unchanged")), "$.items[2].unchangedSince"))
                .isEqualTo(today.minusMonths(18).toString());
    }

    /**
     * After a few runs PostgreSQL may stop planning for the exact values and use one general plan.
     * A list that is fast only with the first kind would then take minutes, so this forces the second.
     */
    @Test
    void theListsStayFastWithAGeneralQueryPlan() {
        execute("""
                INSERT INTO employee (employee_code, full_name, email, country_code, department,
                                      job_title, level, hire_date)
                SELECT n, n, n, 'US', 'Sales', 'Job ' || n % 50, 'L1', DATE '2020-01-01'
                FROM generate_series(1, 10000) AS n
                """);
        execute("""
                INSERT INTO salary_record (employee_id, annual_amount, currency, effective_date, reason)
                SELECT id, 100000, 'USD', DATE '2020-01-01', 'HIRE' FROM employee
                """);
        execute("ANALYZE employee, salary_record");

        execute("ALTER SYSTEM SET plan_cache_mode = force_generic_plan");
        execute("SELECT pg_reload_conf()");
        try { // the client gives up after 5 seconds
            get(token, "/api/insights/roles?country=US").expectStatus().isOk();
            get(token, "/api/insights/outliers").expectStatus().isOk();
            get(token, "/api/insights/outliers?country=US&department=Sales").expectStatus().isOk();
            get(token, "/api/insights/unchanged?country=US").expectStatus().isOk();
        } finally {
            execute("ALTER SYSTEM RESET plan_cache_mode");
            execute("SELECT pg_reload_conf()");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/roles", "/outliers?position=SIDEWAYS", "/outliers?size=101", "/unchanged?page=-1"})
    void refusesAnInvalidRequest(String path) {
        get(token, "/api/insights" + path).expectStatus().isBadRequest();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/roles?country=US", "/outliers", "/unchanged"})
    void needsASignIn(String path) {
        web.get().uri("/api/insights" + path).exchange().expectStatus().isUnauthorized();
    }

    private void assertNames(String path, String... names) {
        List<String> found = read(get(token, "/api/insights" + path).expectStatus().isOk(), "$.items[*].fullName");
        assertThat(found).containsExactly(names);
    }

    private static double number(String json, String path) {
        return JsonPath.<Number>read(json, path).doubleValue();
    }

    /** Hired in Sales at the start of 2020. */
    private long hire(String name, String country, String level, int amount, String currency) {
        long id = database.sql("""
                        INSERT INTO employee (employee_code, full_name, email, country_code, department,
                                              job_title, level, hire_date)
                        VALUES ('%1$s', '%1$s', '%1$s', '%2$s', 'Sales', 'Analyst', '%3$s', DATE '2020-01-01')
                        RETURNING id
                        """.formatted(name, country, level))
                .mapValue(Long.class).one().block();
        execute("""
                INSERT INTO salary_record (employee_id, annual_amount, currency, effective_date, reason)
                VALUES (%d, %d, '%s', DATE '2020-01-01', 'HIRE')
                """.formatted(id, amount, currency));
        return id;
    }

    private void raise(long employeeId, LocalDate date) {
        execute("""
                INSERT INTO salary_record (employee_id, annual_amount, currency, effective_date, reason)
                SELECT id, 110000, 'USD', DATE '%s', 'MERIT' FROM employee WHERE id = %d
                """.formatted(date, employeeId));
    }
}
