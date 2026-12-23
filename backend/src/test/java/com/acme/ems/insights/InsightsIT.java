package com.acme.ems.insights;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.acme.ems.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

class InsightsIT extends ApiTest {

    @Autowired
    JdbcClient jdbc;

    @Test
    void summarizesCurrentPayOfActiveEmployeesInDollars() throws Exception {
        long a = employee("A", "US", "Sales", null);
        salary(a, 90_000, "USD", "2023-01-01");
        salary(a, 100_000, "USD", "2024-01-01");
        salary(a, 500_000, "USD", "2999-01-01"); // scheduled, so not counted yet
        long b = employee("B", "DE", "Sales", null);
        salary(b, 100_000, "EUR", "2023-01-01"); // 110,000 USD
        long c = employee("C", "US", "Finance", null);
        salary(c, 60_000, "USD", "2023-01-01");
        long left = employee("D", "US", "Finance", "2024-01-31");
        salary(left, 900_000, "USD", "2023-01-01");

        mvc.perform(as(adminToken(), get("/api/insights/summary")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.employees").value(3))
                .andExpect(jsonPath("$.totals.payrollUsd").value(270_000.0))
                .andExpect(jsonPath("$.totals.medianUsd").value(100_000.0))
                .andExpect(jsonPath("$.ratesAsOf").value("2026-01-01"))
                .andExpect(jsonPath("$.byCountry[*].name", contains("US", "DE")))
                .andExpect(jsonPath("$.byCountry[0].payrollUsd").value(160_000.0))
                .andExpect(jsonPath("$.byDepartment[0].name").value("Sales"))
                .andExpect(jsonPath("$.byDepartment[0].medianUsd").value(105_000.0));
    }

    @Test
    void worksBeforeAnyoneHasBeenAdded() throws Exception {
        mvc.perform(as(adminToken(), get("/api/insights/summary")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.employees").value(0))
                .andExpect(jsonPath("$.totals.payrollUsd").value(0))
                .andExpect(jsonPath("$.totals.medianUsd").isEmpty());
    }

    private long employee(String code, String country, String department, String lastDay) {
        return jdbc.sql("""
                        INSERT INTO employee (employee_code, full_name, email, country_code, department,
                                              job_title, level, hire_date, termination_date)
                        VALUES (:code, :code, :code, :country, :department, 'Analyst', 'L2',
                                DATE '2023-01-01', CAST(:lastDay AS date))
                        RETURNING id
                        """)
                .param("code", code).param("country", country)
                .param("department", department).param("lastDay", lastDay)
                .query(Long.class).single();
    }

    private void salary(long employeeId, int amount, String currency, String date) {
        jdbc.sql("""
                        INSERT INTO salary_record (employee_id, annual_amount, currency, effective_date, reason)
                        VALUES (:id, :amount, :currency, CAST(:date AS date), 'MERIT')
                        """)
                .param("id", employeeId).param("amount", amount)
                .param("currency", currency).param("date", date)
                .update();
    }
}
