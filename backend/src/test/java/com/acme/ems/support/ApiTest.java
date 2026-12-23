package com.acme.ems.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.test.web.reactive.server.WebTestClient.ResponseSpec;

/** Base for tests that call the API over HTTP, on the real server. Requests commit, as in production. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(PostgresTestConfiguration.class)
public abstract class ApiTest {

    protected WebTestClient web;

    @Autowired
    protected DatabaseClient database;

    @BeforeEach
    void connectAndRemoveEarlierTestData(@LocalServerPort int port) {
        web = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
        execute("TRUNCATE salary_record, employee");
        execute("DELETE FROM user_account WHERE role <> 'ADMIN'");
    }

    protected void execute(String sql) {
        database.sql(sql).then().block();
    }

    /** Signs in as the HR Manager from the test configuration. */
    protected String adminToken() {
        return signIn("test-hr", "test-only-password");
    }

    protected String signIn(String username, String password) {
        return read(login(username, password).expectStatus().isOk(), "$.token");
    }

    protected ResponseSpec login(String username, String password) {
        return send(HttpMethod.POST, null, "/api/auth/login", """
                {"username": "%s", "password": "%s"}""".formatted(username, password));
    }

    protected ResponseSpec get(String token, String path) {
        return web.get().uri(path).headers(headers -> headers.setBearerAuth(token)).exchange();
    }

    protected ResponseSpec post(String token, String path, String json) {
        return send(HttpMethod.POST, token, path, json);
    }

    protected ResponseSpec put(String token, String path, String json) {
        return send(HttpMethod.PUT, token, path, json);
    }

    protected static <T> T read(ResponseSpec response, String jsonPath) {
        return JsonPath.read(bodyOf(response), jsonPath);
    }

    protected static String bodyOf(ResponseSpec response) {
        String body = response.expectBody(String.class).returnResult().getResponseBody();
        assertThat(body).isNotNull();
        return body;
    }

    private ResponseSpec send(HttpMethod method, String token, String path, String json) {
        return web.method(method).uri(path)
                .headers(headers -> {
                    if (token != null) {
                        headers.setBearerAuth(token);
                    }
                })
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(json)
                .exchange();
    }
}
