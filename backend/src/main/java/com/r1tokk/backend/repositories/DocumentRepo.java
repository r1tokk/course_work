package com.r1tokk.backend.repositories;

import com.r1tokk.backend.entities.DocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface DocumentRepo extends JpaRepository<DocumentEntity, Integer> {
    List<DocumentEntity> findByCategoryId(Integer categoryId);
    List<DocumentEntity> findByAuthorId(UUID authorId);

    @Query(nativeQuery = true, value = "SELECT * FROM documents WHERE properties @> cast(:jsonFragment as jsonb)")
    List<DocumentEntity> findByJsonProperties(@Param("jsonFragment") String jsonFragment);

    @Query(nativeQuery = true, value = "SELECT * FROM documents WHERE properties ? :keyName")
    List<DocumentEntity> findByJsonKeyExists(@Param("keyName") String keyName);
}
