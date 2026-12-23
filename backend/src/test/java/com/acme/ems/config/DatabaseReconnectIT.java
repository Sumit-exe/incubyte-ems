package com.acme.ems.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.ems.support.ApiTest;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** A hosted database drops its connections when it restarts or goes to sleep. */
class DatabaseReconnectIT extends ApiTest {

    @Test
    void theNextRequestWorksAfterTheDatabaseDropsEveryConnection() {
        String token = adminToken();
        IntStream.range(0, 20).parallel()
                .forEach(i -> get(token, "/api/insights/summary").expectStatus().isOk());
        assertThat(openConnections()).as("connections to drop").isGreaterThan(2);

        dropEveryConnection();

        get(token, "/api/insights/summary").expectStatus().isOk();
    }

    private long openConnections() {
        return database.sql("SELECT count(*) FROM pg_stat_activity WHERE application_name = 'r2dbc-postgresql'")
                .mapValue(Long.class).one().block();
    }

    /** Ends with the connection running this statement, so the statement itself fails. */
    private void dropEveryConnection() {
        database.sql("""
                        SELECT pg_terminate_backend(pid, 5000) -- waits until it is gone
                        FROM (SELECT pid FROM pg_stat_activity
                              WHERE application_name = 'r2dbc-postgresql'
                              ORDER BY pid = pg_backend_pid()) AS connections
                        """)
                .then().onErrorComplete().block();
    }
}
