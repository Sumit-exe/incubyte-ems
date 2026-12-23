package com.acme.ems.controller;

import com.acme.ems.support.ApiTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HealthIT extends ApiTest {

    @ParameterizedTest
    @ValueSource(strings = {"/api/health", "/api/health/liveness"})
    void reportsUpWithoutSigningIn(String path) {
        web.get().uri(path).exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("UP");
    }

    @Test
    void allowsTheConfiguredFrontendOrigin() {
        web.get().uri("/api/health").header("Origin", "http://localhost:5180").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:5180");
    }

    /** Browsers ask first, without a token. */
    @Test
    void answersTheBrowsersPermissionCheck() {
        web.options().uri("/api/employees/1")
                .header("Origin", "http://localhost:5180")
                .header("Access-Control-Request-Method", "PUT")
                .header("Access-Control-Request-Headers", "authorization,content-type")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:5180");
    }

    @Test
    void refusesOtherOrigins() {
        web.get().uri("/api/health").header("Origin", "https://elsewhere.example").exchange()
                .expectStatus().isForbidden();
    }
}
