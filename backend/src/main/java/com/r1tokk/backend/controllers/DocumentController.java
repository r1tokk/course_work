package com.r1tokk.backend.controllers;

import com.r1tokk.backend.entities.BlockEntity;
import com.r1tokk.backend.entities.DocumentEntity;
import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.exceptions.AuthException;
import com.r1tokk.backend.services.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @GetMapping("/my")
    public ResponseEntity<List<DocumentEntity>> getMyDocuments(@AuthenticationPrincipal UserEntity user) {
        if (user == null || user.getUserId() == null) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return ResponseEntity.ok(documentService.getDocumentsByAuthor(user.getUserId()));
    }

    @GetMapping("/author/{authorId}")
    public ResponseEntity<List<DocumentEntity>> getDocumentsByAuthor(@PathVariable UUID authorId) {
        return ResponseEntity.ok(documentService.getDocumentsByAuthor(authorId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocumentEntity> getDocument(@PathVariable Integer id) {
        return ResponseEntity.ok(documentService.getDocumentById(id));
    }

    @GetMapping("/{id}/blocks")
    public ResponseEntity<List<BlockEntity>> getDocumentBlocks(@PathVariable Integer id) {
        return ResponseEntity.ok(documentService.getDocumentContent(id));
    }

    @GetMapping("/search-meta")
    public ResponseEntity<List<DocumentEntity>> searchByMetadata(@RequestParam String json) {
        return ResponseEntity.ok(documentService.searchDocumentsByJsonMetadata(json));
    }

    @GetMapping("/search-key")
    public ResponseEntity<List<DocumentEntity>> searchByKey(@RequestParam String key) {
        return ResponseEntity.ok(documentService.searchDocumentsByJsonKey(key));
    }
}
