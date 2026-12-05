package com.r1tokk.backend.repositories;

import com.r1tokk.backend.entities.BlockEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface BlockRepo extends JpaRepository<BlockEntity, Integer> {
    List<BlockEntity> findByDocumentIdOrderBySortOrderAsc(Integer documentId);

    void deleteByDocumentId(Integer documentId);

    @Query(nativeQuery = true, value = "SELECT * FROM blocks WHERE to_tsvector('simple', content) @@ to_tsquery('simple', :searchQuery)")
    List<BlockEntity> searchContentFullText(@Param("searchQuery") String searchQuery);
}