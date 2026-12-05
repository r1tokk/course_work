package com.r1tokk.backend.controllers;

import com.r1tokk.backend.entities.DocumentTagEntity;
import com.r1tokk.backend.entities.TagEntity;
import com.r1tokk.backend.services.AuditLogService;
import com.r1tokk.backend.services.TagService;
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
class TagControllerTest {

    @Mock
    private TagService tagService;

    @Mock
    private AuditLogService auditLogService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TagController(tagService, auditLogService))
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @Test
    void tagEndpointsListGetAndAssignTagsWithAudit() throws Exception {
        TagEntity tag = TagEntity.builder().tagId(4).name("gin").build();
        DocumentTagEntity docTag = DocumentTagEntity.builder().documentId(10).tagId(4).build();

        when(tagService.getAllTags()).thenReturn(List.of(tag));
        when(tagService.getTagsForDocument(10)).thenReturn(List.of(docTag));

        mockMvc.perform(get("/api/v1/tags"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("gin"));

        mockMvc.perform(get("/api/v1/tags/document/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tagId").value(4));

        mockMvc.perform(post("/api/v1/tags/document/10/4"))
                .andExpect(status().isOk());

        verify(tagService).assignTagToDocument(10, 4);
        verify(auditLogService).logDocumentAction(10, null, "UPDATE");
    }
}
