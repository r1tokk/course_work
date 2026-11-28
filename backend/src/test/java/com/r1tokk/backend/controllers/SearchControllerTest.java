package com.r1tokk.backend.controllers;

import com.r1tokk.backend.entities.BlockEntity;
import com.r1tokk.backend.services.SearchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SearchControllerTest {

    @Mock
    private SearchService searchService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new SearchController(searchService)).build();
    }

    @Test
    void searchHandlesOptionalAndProvidedUserId() throws Exception {
        UUID userId = UUID.randomUUID();
        BlockEntity block = BlockEntity.builder().blockId(7).content("PostgreSQL GIN").build();

        when(searchService.searchKnowledgeBase("PostgreSQL", null)).thenReturn(List.of(block));
        when(searchService.searchKnowledgeBase("PostgreSQL", userId)).thenReturn(List.of(block));

        mockMvc.perform(get("/api/v1/search").param("query", "PostgreSQL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].blockId").value(7));

        mockMvc.perform(get("/api/v1/search")
                        .param("query", "PostgreSQL")
                        .param("userId", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("PostgreSQL GIN"));
    }
}
