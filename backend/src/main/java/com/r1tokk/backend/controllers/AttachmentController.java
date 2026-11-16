package com.r1tokk.backend.controllers;

import com.r1tokk.backend.entities.AttachmentEntity;
import com.r1tokk.backend.services.AttachmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/attachments")
@RequiredArgsConstructor
public class AttachmentController {

    private final AttachmentService attachmentService;

    @GetMapping("/document/{documentId}")
    public ResponseEntity<List<AttachmentEntity>> getForDocument(@PathVariable Integer documentId) {
        return ResponseEntity.ok(attachmentService.getDocumentAttachments(documentId));
    }

    @GetMapping("/document/{documentId}/pdfs")
    public ResponseEntity<List<AttachmentEntity>> getPdfsForDocument(@PathVariable Integer documentId) {
        return ResponseEntity.ok(attachmentService.getPdfAttachments(documentId));
    }
}