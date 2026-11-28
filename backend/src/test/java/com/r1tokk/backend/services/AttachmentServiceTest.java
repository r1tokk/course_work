package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.AttachmentEntity;
import com.r1tokk.backend.repositories.AttachmentRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttachmentServiceTest {

    @Mock
    private AttachmentRepo attachmentRepo;

    @InjectMocks
    private AttachmentService attachmentService;

    @Test
    void getAttachmentsAndPdfsDelegateToRepository() {
        AttachmentEntity pdf = AttachmentEntity.builder()
                .attachmentId(1)
                .documentId(21)
                .fileName("report.pdf")
                .mimeType("application/pdf")
                .build();

        when(attachmentRepo.findByDocumentId(21)).thenReturn(List.of(pdf));
        when(attachmentRepo.findByDocumentIdAndMimeType(21, "application/pdf")).thenReturn(List.of(pdf));

        assertEquals(1, attachmentService.getDocumentAttachments(21).size());
        assertEquals(1, attachmentService.getPdfAttachments(21).size());
        verify(attachmentRepo).findByDocumentIdAndMimeType(21, "application/pdf");
    }
}
