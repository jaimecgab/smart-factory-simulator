package com.smartfactory.simulator.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class FactoryApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void resetFactory() throws Exception {
        mockMvc.perform(post("/api/factory/reset"))
                .andExpect(status().isOk());
    }

    @Test
    void startsAndStopsFactoryOverHttp() throws Exception {
        mockMvc.perform(post("/api/factory/start"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("RUNNING"))
                .andExpect(jsonPath("$.running").value(true));

        mockMvc.perform(post("/api/factory/stop"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("STOPPED"))
                .andExpect(jsonPath("$.running").value(false));
    }

    @Test
    void returnsConflictWhenInjectingFailureWhileStopped() throws Exception {
        mockMvc.perform(post("/api/factory/failure"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Factory must be running to inject a failure"));
    }

    @Test
    void servesDashboardAndTelemetryEndpoints() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("SMART<span>FACTORY</span>")));

        mockMvc.perform(get("/api/machines"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));

        mockMvc.perform(get("/api/production/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalParts").value(0));
    }
}
