package com.acme.ems.startup.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.ems.support.PostgresTestConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.annotation.DirtiesContext;

/** The loader runs at startup, so its container must not be shared with other tests. */
@SpringBootTest(properties = "app.seed.on-start=true")
@Import(PostgresTestConfiguration.class)
@DirtiesContext
class SeedLoaderIT {

    @Autowired
    SeedLoader loader;

    @Autowired
    DatabaseClient database;

    @Test
    void loadsEveryoneOnceWithAStartingSalary() {
        long salaries = count("salary_record");

        assertThat(count("employee")).isEqualTo(SeedLoader.EMPLOYEE_COUNT);
        assertThat(count("salary_record WHERE reason = 'HIRE'")).isEqualTo(SeedLoader.EMPLOYEE_COUNT);
        assertThat(count("employee WHERE termination_date IS NOT NULL")).isEqualTo(SeedLoader.EMPLOYEE_COUNT / 25);

        loader.run(null);

        assertThat(count("employee")).isEqualTo(SeedLoader.EMPLOYEE_COUNT);
        assertThat(count("salary_record")).isEqualTo(salaries);
    }

    private long count(String source) {
        return database.sql("SELECT count(*) FROM " + source).mapValue(Long.class).one().block();
    }
}
