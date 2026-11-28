package com.r1tokk.backend.controllers;

import com.r1tokk.backend.dto.IndexInfoDto;
import com.r1tokk.backend.services.IndexManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/indexes")
@RequiredArgsConstructor
public class IndexController {

    private final IndexManagementService indexManagementService;

    @GetMapping
    public List<IndexInfoDto> listIndexes() {
        return indexManagementService.getAllIndexesStatus();
    }

    @PostMapping("/ensure")
    public List<IndexInfoDto> ensureDefaultIndexes() {
        indexManagementService.ensureAllIndexesExist();
        return indexManagementService.getAllIndexesStatus();
    }
}