package com.acme.ems.account;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.acme.ems.ApiTest;
import com.jayway.jsonpath.JsonPath;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.web.servlet.ResultActions;

class AccountAccessIT extends ApiTest {

    private static final String PASSWORD = "correct horse";

    @Test
    void aNewAccountCanSignInOnlyAfterApproval() throws Exception {
        int id = register("Asha@Example.com");
        login("asha@example.com", PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(Matchers.containsString("waiting")));

        setAccess(id, true);

        login("asha@example.com", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void removingAccessStopsATokenThatWasAlreadyIssued() throws Exception {
        int id = register("asha@example.com");
        setAccess(id, true);
        String token = signIn("asha@example.com", PASSWORD);
        mvc.perform(as(token, get("/api/employees"))).andExpect(status().isOk());

        setAccess(id, false);

        mvc.perform(as(token, get("/api/employees"))).andExpect(status().isUnauthorized());
        login("asha@example.com", PASSWORD).andExpect(status().isForbidden());
    }

    @Test
    void onlyTheHrManagerManagesAccess() throws Exception {
        int id = register("asha@example.com");
        setAccess(id, true);
        String token = signIn("asha@example.com", PASSWORD);

        mvc.perform(as(token, get("/api/users"))).andExpect(status().isForbidden());
        mvc.perform(json(as(token, put("/api/users/{id}/access", id)), "{\"allowed\": true}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void theHrManagerCannotBeLockedOut() throws Exception {
        String users = mvc.perform(as(adminToken(), get("/api/users")))
                .andReturn().getResponse().getContentAsString();
        int adminId = JsonPath.<java.util.List<Integer>>read(users, "$[?(@.role == 'ADMIN')].id").getFirst();

        mvc.perform(json(as(adminToken(), put("/api/users/{id}/access", adminId)), "{\"allowed\": false}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void doesNotRevealWhetherAnAccountExists() throws Exception {
        register("asha@example.com");

        String wrongPassword = login("asha@example.com", "wrong password")
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();

        login("nobody@example.com", "wrong password")
                .andExpect(status().isUnauthorized())
                .andExpect(content().json(wrongPassword));
    }

    @Test
    void rejectsAnEmailThatIsAlreadyRegistered() throws Exception {
        register("asha@example.com");

        registration("Asha", "ASHA@example.com", PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @ParameterizedTest
    @CsvSource({
        "'', a@example.com, long enough, fullName",
        "Asha, not-an-email, long enough, email",
        "Asha, a@example.com, short, password"
    })
    void explainsWhichFieldIsWrong(String name, String email, String password, String field) throws Exception {
        registration(name, email, password)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors." + field).exists());
    }

    @ParameterizedTest
    @CsvSource({"/api/employees", "/api/insights/summary", "/api/reference", "/api/users"})
    void refusesRequestsWithoutAToken(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
    }

    private int register(String email) throws Exception {
        String body = registration("Asha", email, PASSWORD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions registration(String name, String email, String password) throws Exception {
        return mvc.perform(json(post("/api/auth/register"), """
                {"fullName": "%s", "email": "%s", "password": "%s"}""".formatted(name, email, password)));
    }

    private ResultActions login(String username, String password) throws Exception {
        return mvc.perform(json(post("/api/auth/login"), """
                {"username": "%s", "password": "%s"}""".formatted(username, password)));
    }

    private void setAccess(int id, boolean allowed) throws Exception {
        mvc.perform(json(as(adminToken(), put("/api/users/{id}/access", id)), "{\"allowed\": " + allowed + "}"))
                .andExpect(status().isOk());
    }
}
