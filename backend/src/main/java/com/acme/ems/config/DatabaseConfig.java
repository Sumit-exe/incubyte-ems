package com.acme.ems.config;

import io.r2dbc.spi.ConnectionFactoryOptions;
import io.r2dbc.spi.Option;
import java.time.Duration;
import org.springframework.boot.r2dbc.autoconfigure.R2dbcConnectionDetails;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Connects to PostgreSQL through R2DBC, so no thread waits for a query.
 *
 * <p>Flyway only speaks JDBC. Both take the same address from one setting, so they cannot point at
 * different databases.
 */
@Configuration
class DatabaseConfig {

    private static final String JDBC_PREFIX = "jdbc:";

    /** Named by the PostgreSQL driver, which is not on the compile path. */
    private static final Option<Duration> STATEMENT_TIMEOUT = Option.valueOf("statementTimeout");

    /** There are few connections, so a query that never ends would soon stop every other request. */
    private static final Duration LONGEST_QUERY = Duration.ofSeconds(30);

    @Bean
    R2dbcConnectionDetails r2dbcConnectionDetails(DatabaseProperties database) {
        ConnectionFactoryOptions options = connectionOptions(database);
        return () -> options;
    }

    /** Options in the address, such as {@code sslmode=require}, have the same names in both drivers. */
    static ConnectionFactoryOptions connectionOptions(DatabaseProperties database) {
        String url = database.url();
        if (!url.startsWith(JDBC_PREFIX)) {
            throw new IllegalStateException("SPRING_DATASOURCE_URL must start with jdbc:postgresql://");
        }
        return ConnectionFactoryOptions.parse("r2dbc:" + url.substring(JDBC_PREFIX.length()))
                .mutate()
                .option(ConnectionFactoryOptions.USER, database.username())
                .option(ConnectionFactoryOptions.PASSWORD, database.password())
                .option(STATEMENT_TIMEOUT, LONGEST_QUERY)
                .build();
    }
}
