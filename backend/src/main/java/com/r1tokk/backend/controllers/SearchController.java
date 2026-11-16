package com.r1tokk.backend.controllers;

import com.r1tokk.backend.entities.BlockEntity;
import com.r1tokk.backend.services.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @GetMapping
    public ResponseEntity<List<BlockEntity>> search(
            @RequestParam String query,
            @RequestParam(required = false) UUID userId) {

        return ResponseEntity.ok(searchService.searchKnowledgeBase(query, userId));
    }
}