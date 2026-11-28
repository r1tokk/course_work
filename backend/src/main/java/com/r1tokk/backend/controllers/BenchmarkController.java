package com.r1tokk.backend.controllers;

import com.r1tokk.backend.dto.BenchmarkMode;
import com.r1tokk.backend.dto.BenchmarkResultDto;
import com.r1tokk.backend.dto.BenchmarkScenario;
import com.r1tokk.backend.dto.BenchmarkScenarioDto;
import com.r1tokk.backend.services.BenchmarkService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/benchmarks")
@RequiredArgsConstructor
public class BenchmarkController {

    private final BenchmarkService benchmarkService;

    @GetMapping("/scenarios")
    public List<BenchmarkScenarioDto> listScenarios() {
        return benchmarkService.getAvailableScenarios();
    }

    @RequestMapping(value = "/run/{scenario}", method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<BenchmarkResultDto> runScenario(
            @PathVariable BenchmarkScenario scenario,
            @RequestParam(defaultValue = "5") int iterations,
            @RequestParam(defaultValue = "500") int writeRows,
            @RequestParam(defaultValue = "BOTH") BenchmarkMode mode,
            @RequestParam(defaultValue = "true") boolean includeExplain,
            @RequestParam(required = false) Integer documentId,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(required = false) String ftsQuery,
            @RequestParam(required = false) String jsonFilter,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end
    ) {
        BenchmarkResultDto result = benchmarkService.runScenario(
                scenario, iterations, writeRows, mode, includeExplain,
                documentId, searchTerm, ftsQuery, jsonFilter, start, end
        );
        return ResponseEntity.ok(result);
    }

    @RequestMapping(value = "/run-all", method = {RequestMethod.GET, RequestMethod.POST})
    public List<BenchmarkResultDto> runAll(
            @RequestParam(defaultValue = "5") int iterations,
            @RequestParam(defaultValue = "500") int writeRows,
            @RequestParam(defaultValue = "BOTH") BenchmarkMode mode,
            @RequestParam(defaultValue = "true") boolean includeExplain
    ) {
        return benchmarkService.runAllScenarios(iterations, writeRows, mode, includeExplain);
    }
}
