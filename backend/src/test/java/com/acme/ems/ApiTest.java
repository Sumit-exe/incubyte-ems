package com.acme.ems;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Base for tests that call the API over HTTP. Requests commit, as they do in production. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
public abstract class ApiTest {

    @Autowired
    protected MockMvc mvc;

    @BeforeEach
    void removeEarlierTestData(@Autowired JdbcTemplate jdbc) {
        jdbc.execute("TRUNCATE salary_record, employee");
        jdbc.execute("DELETE FROM user_account WHERE role <> 'ADMIN'");
    }

    /** Signs in as the HR Manager from the test configuration. */
    protected String adminToken() throws Exception {
        return signIn("test-hr", "test-only-password");
    }

    protected String signIn(String username, String password) throws Exception {
        String body = mvc.perform(json(post("/api/auth/login"), """
                        {"username": "%s", "password": "%s"}""".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    protected static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    protected static MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token);
    }
}
