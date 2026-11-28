package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.CategoryEntity;
import com.r1tokk.backend.repositories.CategoryRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepo categoryRepo;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void categoryQueriesDelegateToRepository() {
        CategoryEntity cat = CategoryEntity.builder().categoryId(2).parentCategoryId(1).name("PostgreSQL").path("IT.Databases.PostgreSQL").build();
        when(categoryRepo.findByParentCategoryId(1)).thenReturn(List.of(cat));
        when(categoryRepo.findSubTree("IT.Databases.*")).thenReturn(List.of(cat));
        when(categoryRepo.findAncestors(2)).thenReturn(List.of(cat));

        assertEquals(1, categoryService.getDirectChildren(1).size());
        assertEquals(1, categoryService.getFullSubTree("IT.Databases.*").size());
        assertEquals(1, categoryService.getCategoryAncestors(2).size());
    }
}
