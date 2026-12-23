package com.acme.ems.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.ems.support.ApiTest;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.web.reactive.server.WebTestClient.ResponseSpec;

class AccountAccessIT extends ApiTest {

    private static final String PASSWORD = "correct horse";

    @Test
    void aNewAccountCanSignInOnlyAfterApproval() {
        int id = register("Asha@Example.com");
        assertThat(AccountAccessIT.<String>read(
                login("asha@example.com", PASSWORD).expectStatus().isForbidden(), "$.detail")).contains("waiting");

        setAccess(id, true);

        login("asha@example.com", PASSWORD)
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.user.role").isEqualTo("USER")
                .jsonPath("$.user.passwordHash").doesNotExist();
    }

    @Test
    void removingAccessStopsATokenThatWasAlreadyIssued() {
        int id = register("asha@example.com");
        setAccess(id, true);
        String token = signIn("asha@example.com", PASSWORD);
        get(token, "/api/employees").expectStatus().isOk();

        setAccess(id, false);

        get(token, "/api/employees").expectStatus().isUnauthorized();
        login("asha@example.com", PASSWORD).expectStatus().isForbidden();
    }

    @Test
    void onlyTheHrManagerManagesAccess() {
        int id = register("asha@example.com");
        setAccess(id, true);
        String token = signIn("asha@example.com", PASSWORD);

        get(token, "/api/users").expectStatus().isForbidden().expectBody().jsonPath("$.detail").exists();
        put(token, "/api/users/" + id + "/access", "{\"allowed\": true}").expectStatus().isForbidden();
    }

    @Test
    void theHrManagerCannotBeLockedOut() {
        String token = adminToken();
        List<Integer> adminIds = read(get(token, "/api/users"), "$[?(@.role == 'ADMIN')].id");

        put(token, "/api/users/" + adminIds.getFirst() + "/access", "{\"allowed\": false}")
                .expectStatus().isBadRequest();
    }

    @Test
    void anUnknownAccountIsNotFound() {
        put(adminToken(), "/api/users/999999/access", "{\"allowed\": true}").expectStatus().isNotFound();
    }

    @Test
    void listsTheNewestAccountFirst() {
        register("first@example.com");
        register("second@example.com");

        List<String> usernames = read(get(adminToken(), "/api/users"), "$[*].username");

        assertThat(usernames).containsExactly("second@example.com", "first@example.com", "test-hr");
    }

    @Test
    void doesNotRevealWhetherAnAccountExists() {
        register("asha@example.com");

        String wrongPassword = bodyOf(login("asha@example.com", "wrong password").expectStatus().isUnauthorized());
        String unknownAccount = bodyOf(login("nobody@example.com", "wrong password").expectStatus().isUnauthorized());

        assertThat(unknownAccount).isEqualTo(wrongPassword);
    }

    @Test
    void rejectsAnEmailThatIsAlreadyRegistered() {
        register("asha@example.com");

        registration("Asha", "ASHA@example.com", PASSWORD)
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors.email").exists();
    }

    /** Those that pass the check together are stopped by the database, without a server error. */
    @Test
    void onlyOneOfSeveralSimultaneousRegistrationsSucceeds() {
        List<Integer> statuses = IntStream.range(0, 8).parallel()
                .mapToObj(i -> registration("Asha", "asha@example.com", PASSWORD)
                        .returnResult(String.class).getStatus().value())
                .toList();

        assertThat(statuses).containsOnlyOnce(201).isSubsetOf(201, 400, 409);
        assertThat(statuses).contains(409);
    }

    @ParameterizedTest
    @CsvSource({
        "'', a@example.com, long enough, fullName",
        "Asha, not-an-email, long enough, email",
        "Asha, a@example.com, short, password"
    })
    void explainsWhichFieldIsWrong(String name, String email, String password, String field) {
        registration(name, email, password)
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors." + field).exists();
    }

    @Test
    void everyoneSeesAndRenamesOnlyTheirOwnProfile() {
        setAccess(register("asha@example.com"), true);
        String token = signIn("asha@example.com", PASSWORD);

        get(token, "/api/profile").expectStatus().isOk().expectBody()
                .jsonPath("$.username").isEqualTo("asha@example.com")
                .jsonPath("$.passwordHash").doesNotExist();
        put(token, "/api/profile", "{\"fullName\": \" Asha Rao \", \"role\": \"ADMIN\"}").expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fullName").isEqualTo("Asha Rao")
                .jsonPath("$.role").isEqualTo("USER");
        put(token, "/api/profile", "{\"fullName\": \" \"}").expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors.fullName").exists();

        get(adminToken(), "/api/profile").expectBody().jsonPath("$.fullName").isEqualTo("HR Manager");
        web.get().uri("/api/profile").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void rejectsAPasswordBcryptWouldCutShort() {
        registration("Asha", "a@example.com", "x".repeat(73))
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors.password").exists();
    }

    private int register(String email) {
        String body = bodyOf(registration("Asha", email, PASSWORD).expectStatus().isCreated());
        assertThat(JsonPath.<String>read(body, "$.status")).isEqualTo("PENDING");
        return JsonPath.read(body, "$.id");
    }

    private ResponseSpec registration(String name, String email, String password) {
        return post(null, "/api/auth/register", """
                {"fullName": "%s", "email": "%s", "password": "%s"}""".formatted(name, email, password));
    }

    private void setAccess(int id, boolean allowed) {
        put(adminToken(), "/api/users/" + id + "/access", "{\"allowed\": " + allowed + "}").expectStatus().isOk();
    }
}
