package com.acme.ems.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.ems.support.ApiTest;
import org.junit.jupiter.api.Test;

class QueryTimeLimitIT extends ApiTest {

    @Test
    void aQueryCannotRunForever() {
        String limit = database.sql("SHOW statement_timeout").mapValue(String.class).one().block();

        assertThat(limit).isEqualTo("30s");
    }
}
