package com.r1tokk.backend.controllers;

import com.r1tokk.backend.dto.BenchmarkMode;
import com.r1tokk.backend.dto.BenchmarkOperationResultDto;
import com.r1tokk.backend.dto.BenchmarkPhaseResultDto;
import com.r1tokk.backend.dto.BenchmarkResultDto;
import com.r1tokk.backend.dto.BenchmarkScenario;
import com.r1tokk.backend.dto.BenchmarkScenarioDto;
import com.r1tokk.backend.services.BenchmarkService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class BenchmarkControllerTest {

    @Mock
    private BenchmarkService benchmarkService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        BenchmarkController controller = new BenchmarkController(benchmarkService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void listScenariosReturnsReadAndWriteMetadata() throws Exception {
        BenchmarkScenarioDto dto = BenchmarkScenarioDto.builder()
                .scenario("COMPOSITE_BTREE")
                .description("Read blocks")
                .writeDescription("Insert blocks")
                .tableName("blocks")
                .sqlTemplate("SELECT * FROM blocks")
                .readSqlTemplate("SELECT * FROM blocks")
                .writeSqlTemplate("INSERT INTO blocks ...")
                .indexName("idx_blocks_doc_sort")
                .indexType("B-Tree (Composite)")
                .build();

        when(benchmarkService.getAvailableScenarios()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/v1/benchmarks/scenarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].scenario").value("COMPOSITE_BTREE"))
                .andExpect(jsonPath("$[0].readSqlTemplate").value("SELECT * FROM blocks"))
                .andExpect(jsonPath("$[0].writeSqlTemplate").value("INSERT INTO blocks ..."))
                .andExpect(jsonPath("$[0].writeDescription").value("Insert blocks"));
    }

    @Test
    void runScenarioReturnsBothReadAndWriteResults() throws Exception {
        BenchmarkOperationResultDto readOp = BenchmarkOperationResultDto.builder()
                .operationType("READ")
                .sql("SELECT * FROM blocks WHERE document_id = ? ORDER BY sort_order")
                .iterations(5)
                .withoutIndex(BenchmarkPhaseResultDto.builder().indexed(false).avgTimeMs(10.0).dbExecutionTimeMs(9.0).build())
                .withIndex(BenchmarkPhaseResultDto.builder().indexed(true).avgTimeMs(1.0).dbExecutionTimeMs(0.9).build())
                .avgSpeedupFactor(10.0)
                .dbSpeedupFactor(10.0)
                .build();

        BenchmarkOperationResultDto writeOp = BenchmarkOperationResultDto.builder()
                .operationType("WRITE")
                .sql("INSERT INTO blocks ...")
                .iterations(5)
                .writeRows(300)
                .withoutIndex(BenchmarkPhaseResultDto.builder().indexed(false).avgTimeMs(4.0).dbExecutionTimeMs(3.5).build())
                .withIndex(BenchmarkPhaseResultDto.builder().indexed(true).avgTimeMs(6.0).dbExecutionTimeMs(5.25).build())
                .avgSlowdownFactor(1.5)
                .dbSlowdownFactor(1.5)
                .avgOverheadPercent(50.0)
                .dbOverheadPercent(50.0)
                .build();

        BenchmarkResultDto mockResult = BenchmarkResultDto.builder()
                .scenario(BenchmarkScenario.COMPOSITE_BTREE)
                .mode(BenchmarkMode.BOTH)
                .iterations(5)
                .writeRows(300)
                .readTest(readOp)
                .writeTest(writeOp)
                .avgSpeedupFactor(10.0)
                .writeAvgSlowdownFactor(1.5)
                .writeAvgOverheadPercent(50.0)
                .restoredToDefaultState(true)
                .build();

        when(benchmarkService.runScenario(
                eq(BenchmarkScenario.COMPOSITE_BTREE),
                eq(5),
                eq(300),
                eq(BenchmarkMode.BOTH),
                eq(true),
                isNull(), isNull(), isNull(), isNull(), isNull(), isNull()
        )).thenReturn(mockResult);

        mockMvc.perform(get("/api/v1/benchmarks/run/COMPOSITE_BTREE")
                        .param("iterations", "5")
                        .param("writeRows", "300")
                        .param("mode", "BOTH")
                        .param("includeExplain", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("BOTH"))
                .andExpect(jsonPath("$.writeRows").value(300))
                .andExpect(jsonPath("$.readTest.operationType").value("READ"))
                .andExpect(jsonPath("$.readTest.avgSpeedupFactor").value(10.0))
                .andExpect(jsonPath("$.writeTest.operationType").value("WRITE"))
                .andExpect(jsonPath("$.writeTest.avgSlowdownFactor").value(1.5))
                .andExpect(jsonPath("$.writeTest.avgOverheadPercent").value(50.0));
    }

    @Test
    void runAllSupportsPostAndForwardsModeAndWriteRows() throws Exception {
        when(benchmarkService.runAllScenarios(3, 400, BenchmarkMode.WRITE, false))
                .thenReturn(List.of());

        mockMvc.perform(post("/api/v1/benchmarks/run-all")
                        .param("iterations", "3")
                        .param("writeRows", "400")
                        .param("mode", "WRITE")
                        .param("includeExplain", "false"))
                .andExpect(status().isOk());

        verify(benchmarkService).runAllScenarios(3, 400, BenchmarkMode.WRITE, false);
    }
}
