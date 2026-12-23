package com.acme.ems.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.ems.support.ApiTest;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;
import org.dhatim.fastexcel.reader.CellType;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.dhatim.fastexcel.reader.Row;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.reactive.server.WebTestClient.ResponseSpec;

class EmployeeApiIT extends ApiTest {

    String token;

    @BeforeEach
    void signIn() {
        token = adminToken();
    }

    @Test
    void hiringSavesTheEmployeeWithTheirStartingSalary() {
        int id = hire("E1", "Asha Rao", "IN", "Engineering");

        get(token, "/api/employees/" + id).expectBody()
                .jsonPath("$.fullName").isEqualTo("Asha Rao")
                .jsonPath("$.active").isEqualTo(true)
                .jsonPath("$.annualAmount").isEqualTo(50000.0);
        get(token, "/api/employees/" + id + "/salaries").expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].reason").isEqualTo("HIRE")
                .jsonPath("$[0].createdBy").isEqualTo("test-hr")
                .jsonPath("$[0].createdAt").isNotEmpty();
    }

    @Test
    void aRejectedStartingSalaryLeavesNobodyBehind() {
        tryToHire("E1", "Asha Rao", "e1@acme.example", "IN", "Engineering", "0")
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors.annualAmount").exists();

        assertDirectory("");
    }

    @Test
    void aRaiseChangesCurrentPayAndAScheduledOneDoesNot() {
        int id = hire("E1", "Asha Rao", "IN", "Engineering");

        changeSalary(id, "60000", "2024-04-01", "MERIT").expectStatus().isCreated();
        List<String> states = read(
                changeSalary(id, "70000", "2999-01-01", "MERIT").expectStatus().isCreated(), "$[*].state");

        assertThat(states).containsExactly("SCHEDULED", "CURRENT", "PAST");
        get(token, "/api/employees/" + id).expectBody().jsonPath("$.annualAmount").isEqualTo(60000.0);
    }

    @Test
    void theHistoryReturnedByAChangeIsWhatWasSaved() {
        int id = hire("E1", "Asha Rao", "IN", "Engineering");
        changeSalary(id, "60000", "2024-04-01", "MERIT");

        List<Object> returned = read(changeSalary(id, "61000.50", "2024-04-01", "CORRECTION"), "$[*]['id','state','createdAt']");
        List<Object> saved = read(get(token, "/api/employees/" + id + "/salaries"), "$[*]['id','state','createdAt']");

        assertThat(returned).hasSize(3).isEqualTo(saved);
    }

    @ParameterizedTest
    @CsvSource({
        "60000, 2019-01-01, MERIT, effectiveDate",
        "0, 2024-04-01, MERIT, annualAmount",
        "60000, 2023-01-10, MERIT, effectiveDate",
        "60000, 2024-04-01, HIRE, reason"
    })
    void explainsARejectedSalaryChange(String amount, String date, String reason, String field) {
        int id = hire("E1", "Asha Rao", "IN", "Engineering");

        changeSalary(id, amount, date, reason)
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors." + field).exists();
    }

    /** Without the row lock, several would find the date free and all be saved. */
    @Test
    void onlyOneOfSeveralSimultaneousRaisesOnADateIsSaved() {
        int id = hire("E1", "Asha Rao", "IN", "Engineering");

        List<Integer> statuses = IntStream.range(0, 8).parallel()
                .mapToObj(i -> changeSalary(id, "6000" + i, "2024-04-01", "MERIT")
                        .returnResult(String.class).getStatus().value())
                .toList();

        assertThat(statuses).containsOnlyOnce(201).containsOnly(201, 400);
        get(token, "/api/employees/" + id + "/salaries").expectBody().jsonPath("$.length()").isEqualTo(2);
    }

    @Test
    void codesAndEmailsAreUnique() {
        hire("E1", "Asha Rao", "IN", "Engineering");

        tryToHire("E1", "Other", "other@acme.example", "IN", "Engineering", "50000")
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors.employeeCode").exists();
        tryToHire("E2", "Other", "E1@ACME.example", "IN", "Engineering", "50000")
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors.email").exists();
    }

    @ParameterizedTest
    @CsvSource({"XX, Sales, countryCode", "IN, Catering, department"})
    void refusesChoicesThatAreNotOnOffer(String country, String department, String field) {
        tryToHire("E1", "Asha Rao", "a@acme.example", country, department, "50000")
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors." + field).exists();
    }

    @Test
    void editingCanMarkSomeoneAsLeftAndUndoIt() {
        int id = hire("E1", "Asha Rao", "IN", "Engineering");

        update(id, "Asha Rao-Iyer", "\"2024-06-30\"").expectStatus().isOk().expectBody()
                .jsonPath("$.fullName").isEqualTo("Asha Rao-Iyer")
                .jsonPath("$.active").isEqualTo(false);
        update(id, "Asha Rao-Iyer", "null").expectBody().jsonPath("$.active").isEqualTo(true);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2024-03-31", "2023-01-09"})
    void theLastDayCannotComeBeforeASalaryChangeOrTheHireDate(String lastDay) {
        int id = hire("E1", "Asha Rao", "IN", "Engineering");
        changeSalary(id, "60000", "2024-04-01", "MERIT");

        update(id, "Asha Rao", "\"" + lastDay + "\"")
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors.terminationDate").exists();
        update(id, "Asha Rao", "\"2024-04-01\"").expectStatus().isOk();
    }

    @Test
    void searchesFiltersSortsAndPages() {
        hire("E1", "Asha Rao", "IN", "Engineering");
        hire("E2", "Ben Hall", "GB", "Sales");
        int left = hire("E3", "Cara_Lee", "IN", "Sales");
        update(left, "Cara_Lee", "\"2024-06-30\"");

        assertDirectory("search=ben", "Ben Hall");
        assertDirectory("search=E2", "Ben Hall");
        assertDirectory("search=_", "Cara_Lee"); // not a wildcard
        assertDirectory("country=IN&active=true", "Asha Rao");
        assertDirectory("active=false", "Cara_Lee");
        assertDirectory("level=L5");
        assertDirectory("department=Sales&descending=true", "Cara_Lee", "Ben Hall");
        assertDirectory("sort=department", "Asha Rao", "Ben Hall", "Cara_Lee");
        get(token, "/api/employees?size=2&page=1").expectBody()
                .jsonPath("$.total").isEqualTo(3)
                .jsonPath("$.items.length()").isEqualTo(1)
                .jsonPath("$.items[0].fullName").isEqualTo("Cara_Lee");
    }

    @Test
    void exportsEveryoneWhoMatchesToExcel() throws IOException {
        hire("E1", "Asha Rao", "IN", "Engineering");
        hire("E2", "José, Ben", "GB", "Sales");
        int left = hire("E3", "=Cara", "IN", "Sales");
        update(left, "=Cara", "\"2024-06-30\"");

        byte[] file = get(token, "/api/employees/export?department=Sales&descending=true")
                .expectStatus().isOk()
                .expectHeader().contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .expectBody().returnResult().getResponseBody();

        try (ReadableWorkbook workbook = new ReadableWorkbook(new ByteArrayInputStream(file))) {
            List<Row> rows = workbook.getFirstSheet().read();
            assertThat(rows).extracting(row -> row.getCellText(1)).containsExactly("Full name", "José, Ben", "=Cara");
            Row ben = rows.get(1);
            assertThat(ben.getCellText(3)).isEqualTo("United Kingdom");
            assertThat(ben.getCellAsDate(7)).contains(LocalDateTime.of(2023, 1, 10, 0, 0));
            assertThat(ben.getCellAsDate(8)).isEmpty();
            assertThat(ben.getCellAsNumber(9)).hasValueSatisfying(pay -> assertThat(pay).isEqualByComparingTo("50000"));
            Row cara = rows.get(2);
            assertThat(cara.getCell(1).getType()).isEqualTo(CellType.STRING); // not run as a formula
            assertThat(cara.getCellAsDate(8)).contains(LocalDateTime.of(2024, 6, 30, 0, 0));
        }
    }

    @Test
    void anExportWithoutMatchesHasOnlyTheHeader() throws IOException {
        byte[] file = get(token, "/api/employees/export").expectBody().returnResult().getResponseBody();

        try (ReadableWorkbook workbook = new ReadableWorkbook(new ByteArrayInputStream(file))) {
            assertThat(workbook.getFirstSheet().read()).filteredOn(row -> !row.getCellText(0).isEmpty()).hasSize(1);
        }
    }

    @Test
    void theExportNeedsASignInAndAValidOrder() {
        web.get().uri("/api/employees/export").exchange().expectStatus().isUnauthorized();
        get(token, "/api/employees/export?sort=salary").expectStatus().isBadRequest();
    }

    @ParameterizedTest
    @ValueSource(strings = {"sort=id;DROP TABLE employee", "size=101", "size=0", "page=-1", "page=x"})
    void refusesAnInvalidSearch(String query) {
        get(token, "/api/employees?" + query).expectStatus().isBadRequest();
    }

    @Test
    void refusesABodyItCannotRead() {
        post(token, "/api/employees", "{not json").expectStatus().isBadRequest();
    }

    @Test
    void anUnknownEmployeeIsNotFound() {
        get(token, "/api/employees/999999").expectStatus().isNotFound();
        get(token, "/api/employees/999999/salaries").expectStatus().isNotFound();
        update(999999, "Nobody", "null").expectStatus().isNotFound();
        changeSalary(999999, "60000", "2024-04-01", "MERIT").expectStatus().isNotFound();
    }

    private void assertDirectory(String query, String... names) {
        List<String> found = read(get(token, "/api/employees?" + query).expectStatus().isOk(), "$.items[*].fullName");
        assertThat(found).containsExactly(names);
    }

    private int hire(String code, String name, String country, String department) {
        return read(tryToHire(code, name, code + "@acme.example", country, department, "50000")
                .expectStatus().isCreated(), "$.id");
    }

    private ResponseSpec tryToHire(
            String code, String name, String email, String country, String department, String amount) {
        return post(token, "/api/employees", """
                {"employeeCode": "%s", "fullName": "%s", "email": "%s", "countryCode": "%s", "department": "%s",
                 "jobTitle": "Analyst", "level": "L2", "hireDate": "2023-01-10",
                 "annualAmount": %s, "currency": "USD"}"""
                .formatted(code, name, email, country, department, amount));
    }

    private ResponseSpec update(int id, String name, String terminationDate) {
        return put(token, "/api/employees/" + id, """
                {"employeeCode": "X%d", "fullName": "%s", "email": "x%d@acme.example", "countryCode": "IN",
                 "department": "Sales", "jobTitle": "Analyst", "level": "L2", "terminationDate": %s}"""
                .formatted(id, name, id, terminationDate));
    }

    private ResponseSpec changeSalary(int id, String amount, String date, String reason) {
        return post(token, "/api/employees/" + id + "/salaries", """
                {"annualAmount": %s, "currency": "USD", "effectiveDate": "%s", "reason": "%s"}"""
                .formatted(amount, date, reason));
    }
}
