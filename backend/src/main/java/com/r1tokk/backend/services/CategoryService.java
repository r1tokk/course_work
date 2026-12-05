package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.CategoryEntity;
import com.r1tokk.backend.repositories.CategoryRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepo categoryRepo;

    @Transactional(readOnly = true)
    public List<CategoryEntity> getAllCategories() {
        return categoryRepo.findAll().stream()
                .sorted(java.util.Comparator.comparing(
                        CategoryEntity::getPath,
                        java.util.Comparator.nullsLast(String::compareTo)
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryEntity> getDirectChildren(Integer parentId) {
        return categoryRepo.findByParentCategoryId(parentId);
    }

    @Transactional(readOnly = true)
    public List<CategoryEntity> getFullSubTree(String lquery) {
        return categoryRepo.findSubTree(lquery);
    }

    @Transactional(readOnly = true)
    public List<CategoryEntity> getCategoryAncestors(Integer categoryId) {
        return categoryRepo.findAncestors(categoryId);
    }
}