package com.r1tokk.backend.repositories;

import com.r1tokk.backend.entities.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface CategoryRepo extends JpaRepository<CategoryEntity, Integer> {
    List<CategoryEntity> findByParentCategoryId(Integer parentCategoryId);

    @Query(nativeQuery = true, value = "SELECT * FROM categories WHERE path ~ cast(:lquery as lquery)")
    List<CategoryEntity> findSubTree(@Param("lquery") String lquery);

    @Query(nativeQuery = true, value = "SELECT * FROM categories WHERE path @> (SELECT path FROM categories WHERE category_id = :id)")
    List<CategoryEntity> findAncestors(@Param("id") Integer categoryId);
}
