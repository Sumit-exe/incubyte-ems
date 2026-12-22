package com.acme.ems;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
class ApplicationHealthIT {

    @Autowired
    MockMvc mvc;

    @Test
    void reportsUpWhenTheDatabaseIsReachable() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void allowsTheConfiguredFrontendOrigin() throws Exception {
        mvc.perform(get("/api/health").header("Origin", "http://localhost:5180"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5180"));
    }

    @Test
    void refusesOtherOrigins() throws Exception {
        mvc.perform(get("/api/health").header("Origin", "https://elsewhere.example"))
                .andExpect(status().isForbidden());
    }
}
