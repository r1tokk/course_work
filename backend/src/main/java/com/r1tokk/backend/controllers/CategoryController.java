package com.r1tokk.backend.controllers;

import com.r1tokk.backend.entities.CategoryEntity;
import com.r1tokk.backend.services.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ResponseEntity<List<CategoryEntity>> getAllCategories() {
        return ResponseEntity.ok(categoryService.getAllCategories());
    }

    @GetMapping("/{id}/children")
    public ResponseEntity<List<CategoryEntity>> getChildren(@PathVariable Integer id) {
        return ResponseEntity.ok(categoryService.getDirectChildren(id));
    }

    @GetMapping("/tree")
    public ResponseEntity<List<CategoryEntity>> getSubTree(@RequestParam String lquery) {
        // Example: /api/v1/categories/tree?lquery=IT.Databases.*
        return ResponseEntity.ok(categoryService.getFullSubTree(lquery));
    }
}