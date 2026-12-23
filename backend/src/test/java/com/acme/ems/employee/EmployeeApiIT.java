package com.acme.ems.employee;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.acme.ems.ApiTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class EmployeeApiIT extends ApiTest {

    String token;

    @BeforeEach
    void signIn() throws Exception {
        token = adminToken();
    }

    @Test
    void hiringSavesTheEmployeeWithTheirStartingSalary() throws Exception {
        int id = hire("E1", "Asha Rao", "IN", "Engineering");

        mvc.perform(as(token, get("/api/employees/{id}", id)))
                .andExpect(jsonPath("$.fullName").value("Asha Rao"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.annualAmount").value(50000.0));
        mvc.perform(as(token, get("/api/employees/{id}/salaries", id)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].reason").value("HIRE"))
                .andExpect(jsonPath("$[0].createdBy").value("test-hr"));
    }

    @Test
    void aRaiseChangesCurrentPayAndAScheduledOneDoesNot() throws Exception {
        int id = hire("E1", "Asha Rao", "IN", "Engineering");

        changeSalary(id, "60000", "2024-04-01", "MERIT").andExpect(status().isCreated());
        changeSalary(id, "70000", "2999-01-01", "MERIT")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[*].state", contains("SCHEDULED", "CURRENT", "PAST")));

        mvc.perform(as(token, get("/api/employees/{id}", id)))
                .andExpect(jsonPath("$.annualAmount").value(60000.0));
    }

    @Test
    void explainsARejectedSalaryChange() throws Exception {
        int id = hire("E1", "Asha Rao", "IN", "Engineering");

        changeSalary(id, "60000", "2019-01-01", "MERIT")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.effectiveDate").exists());
        changeSalary(id, "0", "2024-04-01", "MERIT")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.annualAmount").exists());
    }

    @Test
    void codesAndEmailsAreUnique() throws Exception {
        hire("E1", "Asha Rao", "IN", "Engineering");

        tryToHire("E1", "Other", "other@acme.example", "IN", "Engineering")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.employeeCode").exists());
        tryToHire("E2", "Other", "E1@ACME.example", "IN", "Engineering")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void editingCanMarkSomeoneAsLeftAndUndoIt() throws Exception {
        int id = hire("E1", "Asha Rao", "IN", "Engineering");

        update(id, "Asha Rao-Iyer", "\"2024-06-30\"")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Asha Rao-Iyer"))
                .andExpect(jsonPath("$.active").value(false));
        update(id, "Asha Rao-Iyer", "null")
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void theLastDayCannotComeBeforeASalaryChange() throws Exception {
        int id = hire("E1", "Asha Rao", "IN", "Engineering");
        changeSalary(id, "60000", "2024-04-01", "MERIT");

        update(id, "Asha Rao", "\"2024-03-31\"")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.terminationDate").exists());
    }

    @Test
    void searchesFiltersSortsAndPages() throws Exception {
        hire("E1", "Asha Rao", "IN", "Engineering");
        hire("E2", "Ben Hall", "GB", "Sales");
        int left = hire("E3", "Cara_Lee", "IN", "Sales");
        update(left, "Cara_Lee", "\"2024-06-30\"");

        assertDirectory("search=ben", "Ben Hall");
        assertDirectory("search=E2", "Ben Hall");
        assertDirectory("search=_", "Cara_Lee"); // not a wildcard
        assertDirectory("country=IN&active=true", "Asha Rao");
        assertDirectory("active=false", "Cara_Lee");
        assertDirectory("department=Sales&descending=true", "Cara_Lee", "Ben Hall");
        mvc.perform(as(token, get("/api/employees?size=2&page=1")))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.items[*].fullName", contains("Cara_Lee")));
    }

    @Test
    void refusesAnUnknownSortColumn() throws Exception {
        mvc.perform(as(token, get("/api/employees").param("sort", "id; DROP TABLE employee")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anUnknownEmployeeIsNotFound() throws Exception {
        mvc.perform(as(token, get("/api/employees/999999"))).andExpect(status().isNotFound());
        mvc.perform(as(token, get("/api/employees/999999/salaries"))).andExpect(status().isNotFound());
    }

    private void assertDirectory(String query, String... names) throws Exception {
        mvc.perform(as(token, get("/api/employees?" + query)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].fullName", contains(names)));
    }

    private int hire(String code, String name, String country, String department) throws Exception {
        String body = tryToHire(code, name, code + "@acme.example", country, department)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions tryToHire(String code, String name, String email, String country, String department)
            throws Exception {
        return mvc.perform(json(as(token, post("/api/employees")), """
                {"employeeCode": "%s", "fullName": "%s", "email": "%s", "countryCode": "%s", "department": "%s",
                 "jobTitle": "Analyst", "level": "L2", "hireDate": "2023-01-10",
                 "annualAmount": 50000, "currency": "USD"}""".formatted(code, name, email, country, department)));
    }

    private ResultActions update(int id, String name, String terminationDate) throws Exception {
        return mvc.perform(json(as(token, put("/api/employees/{id}", id)), """
                {"employeeCode": "X%d", "fullName": "%s", "email": "x%d@acme.example", "countryCode": "IN",
                 "department": "Sales", "jobTitle": "Analyst", "level": "L2", "terminationDate": %s}"""
                .formatted(id, name, id, terminationDate)));
    }

    private ResultActions changeSalary(int id, String amount, String date, String reason) throws Exception {
        return mvc.perform(json(as(token, post("/api/employees/{id}/salaries", id)), """
                {"annualAmount": %s, "currency": "USD", "effectiveDate": "%s", "reason": "%s"}"""
                .formatted(amount, date, reason)));
    }
}
