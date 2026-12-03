package com.r1tokk.backend.controllers;

import com.r1tokk.backend.dto.DocumentAuditLogDto;
import com.r1tokk.backend.entities.AuditLogEntity;
import com.r1tokk.backend.services.AuditLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuditLogControllerTest {

    @Mock
    private AuditLogService auditLogService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuditLogController(auditLogService)).build();
    }

    @Test
    void getLogsAndDocumentLogsReturnExpectedEntries() throws Exception {
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 0, 0, 0);
        LocalDateTime end = LocalDateTime.of(2026, 1, 7, 0, 0, 0);
        AuditLogEntity entry = AuditLogEntity.builder().logId(99L).action("UPDATE").documentId(10).build();

        when(auditLogService.getLogsInTimeframe(start, end)).thenReturn(List.of(entry));

        mockMvc.perform(get("/api/v1/audit-logs")
                        .param("start", "2026-01-01T00:00:00")
                        .param("end", "2026-01-07T00:00:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].logId").value(99))
                .andExpect(jsonPath("$[0].action").value("UPDATE"));

        DocumentAuditLogDto docLog = DocumentAuditLogDto.builder()
                .logId(105L)
                .documentId(10)
                .username("admin")
                .action("EDIT")
                .build();
        when(auditLogService.getLogsForDocument(10)).thenReturn(List.of(docLog));

        mockMvc.perform(get("/api/v1/audit-logs/document/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].logId").value(105))
                .andExpect(jsonPath("$[0].username").value("admin"))
                .andExpect(jsonPath("$[0].action").value("EDIT"));
    }
}
