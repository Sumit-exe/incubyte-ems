package com.acme.ems.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.ems.PostgresTestConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.annotation.DirtiesContext;

/** The loader runs at startup, so its container must not be shared with other tests. */
@SpringBootTest(properties = "app.seed.on-start=true")
@Import(PostgresTestConfiguration.class)
@DirtiesContext
class SeedLoaderIT {

    @Autowired
    SeedLoader loader;

    @Autowired
    JdbcClient jdbc;

    @Test
    void loadsEveryoneOnceWithAStartingSalary() {
        long salaries = count("salary_record");

        assertThat(count("employee")).isEqualTo(SeedLoader.EMPLOYEE_COUNT);
        assertThat(count("salary_record WHERE reason = 'HIRE'")).isEqualTo(SeedLoader.EMPLOYEE_COUNT);

        loader.run(null);

        assertThat(count("employee")).isEqualTo(SeedLoader.EMPLOYEE_COUNT);
        assertThat(count("salary_record")).isEqualTo(salaries);
    }

    private long count(String source) {
        return jdbc.sql("SELECT count(*) FROM " + source).query(Long.class).single();
    }
}
