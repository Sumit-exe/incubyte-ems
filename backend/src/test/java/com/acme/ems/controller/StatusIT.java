package com.acme.ems.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.ems.support.ApiTest;
import org.junit.jupiter.api.Test;

class StatusIT extends ApiTest {

    @Test
    void countsUnexpectedErrorsButNotMistakesInRequests() {
        String token = adminToken();
        int before = errors();

        get(token, "/api/employees/999999").expectStatus().isNotFound();
        login("test-hr", "wrong password").expectStatus().isUnauthorized();
        assertThat(errors()).isEqualTo(before);

        execute("ALTER TABLE employee RENAME TO employee_away");
        try {
            get(token, "/api/employees").expectStatus().is5xxServerError();
        } finally {
            execute("ALTER TABLE employee_away RENAME TO employee");
        }
        assertThat(errors()).isEqualTo(before + 1);
    }

    /** Asked without signing in, as the check from outside does. */
    private int errors() {
        return read(web.get().uri("/api/status").exchange().expectStatus().isOk(), "$.errorsInLastHour");
    }
}
