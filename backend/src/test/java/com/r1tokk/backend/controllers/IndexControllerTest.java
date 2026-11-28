package com.r1tokk.backend.controllers;

import com.r1tokk.backend.dto.IndexInfoDto;
import com.r1tokk.backend.services.IndexManagementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class IndexControllerTest {

    @Mock
    private IndexManagementService indexManagementService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new IndexController(indexManagementService)).build();
    }

    @Test
    void listAndEnsureIndexesReturnStatuses() throws Exception {
        IndexInfoDto info = IndexInfoDto.builder()
                .id("COMPOSITE_BTREE_BLOCKS")
                .indexName("idx_blocks_doc_sort")
                .tableName("blocks")
                .exists(true)
                .build();

        when(indexManagementService.getAllIndexesStatus()).thenReturn(List.of(info));

        mockMvc.perform(get("/api/v1/indexes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].indexName").value("idx_blocks_doc_sort"));

        mockMvc.perform(post("/api/v1/indexes/ensure"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].exists").value(true));

        verify(indexManagementService).ensureAllIndexesExist();
    }
}
