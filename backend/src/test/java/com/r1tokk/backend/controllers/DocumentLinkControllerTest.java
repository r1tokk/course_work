package com.r1tokk.backend.controllers;

import com.r1tokk.backend.entities.DocumentLinkEntity;
import com.r1tokk.backend.services.AuditLogService;
import com.r1tokk.backend.services.DocumentLinkService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DocumentLinkControllerTest {

    @Mock
    private DocumentLinkService documentLinkService;

    @Mock
    private AuditLogService auditLogService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new DocumentLinkController(documentLinkService, auditLogService))
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @Test
    void incomingOutgoingAndCreateEndpointsWorkWithAudit() throws Exception {
        DocumentLinkEntity link = DocumentLinkEntity.builder()
                .sourceDocId(1)
                .targetDocId(2)
                .linkType("RELATED")
                .build();

        when(documentLinkService.getIncomingLinks(2)).thenReturn(List.of(link));
        when(documentLinkService.getOutgoingLinks(1)).thenReturn(List.of(link));

        mockMvc.perform(get("/api/v1/links/incoming/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sourceDocId").value(1));

        mockMvc.perform(get("/api/v1/links/outgoing/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].targetDocId").value(2));

        mockMvc.perform(post("/api/v1/links")
                        .param("sourceId", "1")
                        .param("targetId", "2")
                        .param("type", "RELATED"))
                .andExpect(status().isOk());

        verify(documentLinkService).createLink(1, 2, "RELATED");
        verify(auditLogService).logDocumentAction(1, null, "UPDATE");
    }
}
