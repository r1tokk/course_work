package com.r1tokk.backend.controllers;

import com.r1tokk.backend.entities.AttachmentEntity;
import com.r1tokk.backend.services.AttachmentService;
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
class AttachmentControllerTest {

    @Mock
    private AttachmentService attachmentService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AttachmentController(attachmentService)).build();
    }

    @Test
    void attachmentEndpointsReturnAllAndPdfs() throws Exception {
        AttachmentEntity att = AttachmentEntity.builder()
                .attachmentId(5)
                .documentId(21)
                .fileName("slides.pdf")
                .mimeType("application/pdf")
                .build();

        when(attachmentService.getDocumentAttachments(21)).thenReturn(List.of(att));
        when(attachmentService.getPdfAttachments(21)).thenReturn(List.of(att));

        mockMvc.perform(get("/api/v1/attachments/document/21"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fileName").value("slides.pdf"));

        mockMvc.perform(get("/api/v1/attachments/document/21/pdfs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].mimeType").value("application/pdf"));
    }
}
