package com.r1tokk.backend.controllers;

import com.r1tokk.backend.entities.CategoryEntity;
import com.r1tokk.backend.services.CategoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CategoryControllerTest {

    @Mock
    private CategoryService categoryService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CategoryController(categoryService)).build();
    }

    @Test
    void childrenAndTreeEndpointsReturnCategories() throws Exception {
        CategoryEntity cat = CategoryEntity.builder().categoryId(3).parentCategoryId(1).name("DB").path("IT.DB").build();
        when(categoryService.getDirectChildren(1)).thenReturn(List.of(cat));
        when(categoryService.getFullSubTree("IT.*")).thenReturn(List.of(cat));

        mockMvc.perform(get("/api/v1/categories/1/children"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("DB"));

        mockMvc.perform(get("/api/v1/categories/tree").param("lquery", "IT.*"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].path").value("IT.DB"));
    }
}
