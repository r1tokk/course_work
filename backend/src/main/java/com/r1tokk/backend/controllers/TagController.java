package com.r1tokk.backend.controllers;

import com.r1tokk.backend.entities.DocumentTagEntity;
import com.r1tokk.backend.entities.TagEntity;
import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.services.AuditLogService;
import com.r1tokk.backend.services.TagService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tags")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;
    private final AuditLogService auditLogService;

    @GetMapping
    public ResponseEntity<List<TagEntity>> getAllTags() {
        return ResponseEntity.ok(tagService.getAllTags());
    }

    @GetMapping("/document/{documentId}")
    public ResponseEntity<List<DocumentTagEntity>> getTagsForDocument(@PathVariable Integer documentId) {
        return ResponseEntity.ok(tagService.getTagsForDocument(documentId));
    }

    @PostMapping("/document/{documentId}/{tagId}")
    public ResponseEntity<Void> assignTag(
            @PathVariable Integer documentId,
            @PathVariable Integer tagId,
            @AuthenticationPrincipal UserEntity user
    ) {
        tagService.assignTagToDocument(documentId, tagId);
        auditLogService.logDocumentAction(documentId, user != null ? user.getUserId() : null, "UPDATE");
        return ResponseEntity.ok().build();
    }
}
