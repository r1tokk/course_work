package com.r1tokk.backend.controllers;

import com.r1tokk.backend.entities.BlockEntity;
import com.r1tokk.backend.entities.DocumentEntity;
import com.r1tokk.backend.services.DocumentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DocumentControllerTest {

    @Mock
    private DocumentService documentService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new DocumentController(documentService)).build();
    }

    @Test
    void documentEndpointsReturnExpectedData() throws Exception {
        DocumentEntity doc = DocumentEntity.builder().documentId(10).title("Indexes").build();
        BlockEntity block = BlockEntity.builder().blockId(1).documentId(10).blockType("TEXT").content("B-Tree").sortOrder(1).build();

        when(documentService.getDocumentById(10)).thenReturn(doc);
        when(documentService.getDocumentContent(10)).thenReturn(List.of(block));
        when(documentService.searchDocumentsByJsonMetadata("{\"status\":\"published\"}")).thenReturn(List.of(doc));
        when(documentService.searchDocumentsByJsonKey("status")).thenReturn(List.of(doc));

        mockMvc.perform(get("/api/v1/documents/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Indexes"));

        mockMvc.perform(get("/api/v1/documents/10/blocks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("B-Tree"));

        mockMvc.perform(get("/api/v1/documents/search-meta").param("json", "{\"status\":\"published\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].documentId").value(10));

        mockMvc.perform(get("/api/v1/documents/search-key").param("key", "status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].documentId").value(10));
    }
}
