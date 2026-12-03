package com.r1tokk.backend.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminControllerTest {

    @Test
    void getServerInfoReturnsConfiguredInstanceAndMetadata() throws Exception {
        AdminController controller = new AdminController("backend-1", 8080, true);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/api/v1/admin/server-info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instanceName").value("backend-1"))
                .andExpect(jsonPath("$.port").value(8080))
                .andExpect(jsonPath("$.initIndexesOnStartup").value(true))
                .andExpect(jsonPath("$.hostname").isNotEmpty())
                .andExpect(jsonPath("$.javaVersion").isNotEmpty())
                .andExpect(jsonPath("$.startedAt").isNotEmpty())
                .andExpect(jsonPath("$.uptimeSeconds").isNumber());
    }

    @Test
    void getServerInfoFallsBackToHostnameWhenInstanceNameBlank() throws Exception {
        AdminController controller = new AdminController("   ", 8081, false);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/api/v1/admin/server-info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instanceName").isNotEmpty())
                .andExpect(jsonPath("$.port").value(8081))
                .andExpect(jsonPath("$.initIndexesOnStartup").value(false));
    }
}
