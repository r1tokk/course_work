package com.r1tokk.backend.controllers;

import com.r1tokk.backend.entities.DocumentLinkEntity;
import com.r1tokk.backend.services.DocumentLinkService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/links")
@RequiredArgsConstructor
public class DocumentLinkController {

    private final DocumentLinkService documentLinkService;

    @GetMapping("/incoming/{targetDocId}")
    public ResponseEntity<List<DocumentLinkEntity>> getIncoming(@PathVariable Integer targetDocId) {
        return ResponseEntity.ok(documentLinkService.getIncomingLinks(targetDocId));
    }

    @GetMapping("/outgoing/{sourceDocId}")
    public ResponseEntity<List<DocumentLinkEntity>> getOutgoing(@PathVariable Integer sourceDocId) {
        return ResponseEntity.ok(documentLinkService.getOutgoingLinks(sourceDocId));
    }

    @PostMapping
    public ResponseEntity<Void> createLink(
            @RequestParam Integer sourceId,
            @RequestParam Integer targetId,
            @RequestParam String type) {
        documentLinkService.createLink(sourceId, targetId, type);
        return ResponseEntity.ok().build();
    }
}