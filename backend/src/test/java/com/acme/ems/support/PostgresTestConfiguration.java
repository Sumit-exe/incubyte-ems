package com.acme.ems.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Starts a throwaway PostgreSQL, the same version as docker-compose.yml. */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {

    @Bean(initMethod = "start")
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:18-alpine");
    }

    /** Uses the application's own settings, so tests also cover turning them into connections. */
    @Bean
    DynamicPropertyRegistrar databaseProperties(PostgreSQLContainer postgres) {
        return registry -> {
            registry.add("app.database.url", postgres::getJdbcUrl);
            registry.add("app.database.username", postgres::getUsername);
            registry.add("app.database.password", postgres::getPassword);
        };
    }
}
