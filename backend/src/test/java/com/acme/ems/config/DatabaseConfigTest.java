package com.acme.ems.config;

import static io.r2dbc.spi.ConnectionFactoryOptions.DATABASE;
import static io.r2dbc.spi.ConnectionFactoryOptions.HOST;
import static io.r2dbc.spi.ConnectionFactoryOptions.PASSWORD;
import static io.r2dbc.spi.ConnectionFactoryOptions.PORT;
import static io.r2dbc.spi.ConnectionFactoryOptions.USER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import io.r2dbc.postgresql.PostgresqlConnectionFactoryProvider;
import io.r2dbc.postgresql.client.SSLConfig;
import io.r2dbc.postgresql.client.SSLMode;
import io.r2dbc.spi.ConnectionFactoryOptions;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class DatabaseConfigTest {

    @Test
    void readsALocalJdbcAddress() {
        ConnectionFactoryOptions options = options("jdbc:postgresql://localhost:5433/ems");

        assertThat(options.getValue(HOST)).isEqualTo("localhost");
        assertThat(options.getValue(PORT)).isEqualTo(5433);
        assertThat(options.getValue(DATABASE)).isEqualTo("ems");
        assertThat(options.getValue(USER)).isEqualTo("someone");
        assertThat(options.getValue(PASSWORD)).isEqualTo("p@ss/word?");
    }

    /** Losing sslmode here would send salaries to a hosted database unencrypted. */
    @Test
    void keepsEncryptionRequiredByAHostedDatabase() {
        ConnectionFactoryOptions options =
                options("jdbc:postgresql://ep-example.neon.tech/ems?sslmode=require&channel_binding=require");

        Object connection = PostgresqlConnectionFactoryProvider.builder(options).build();
        SSLConfig ssl = ReflectionTestUtils.invokeMethod(connection, "getSslConfig");
        assertThat(ssl.getSslMode()).isEqualTo(SSLMode.REQUIRE);
    }

    @Test
    void explainsAnAddressInTheWrongForm() {
        assertThatIllegalStateException()
                .isThrownBy(() -> options("postgresql://localhost/ems"))
                .withMessageContaining("SPRING_DATASOURCE_URL");
    }

    private static ConnectionFactoryOptions options(String url) {
        return DatabaseConfig.connectionOptions(new DatabaseProperties(url, "someone", "p@ss/word?"));
    }
}
