package com.acme.ems.controller;

import com.acme.ems.support.ApiTest;
import org.junit.jupiter.api.Test;

class ReferenceIT extends ApiTest {

    @Test
    void offersTheChoicesUsedInForms() {
        get(adminToken(), "/api/reference").expectStatus().isOk().expectBody()
                .jsonPath("$.countries.length()").isEqualTo(7)
                .jsonPath("$.countries[0].currency").isEqualTo("AUD")
                .jsonPath("$.currencies").isArray()
                .jsonPath("$.departments").isArray()
                .jsonPath("$.levels[0]").isEqualTo("L1");
    }
}
