package com.r1tokk.backend.repositories;

import com.r1tokk.backend.entities.SearchHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface SearchHistoryRepo extends JpaRepository<SearchHistoryEntity, Long> {
    List<SearchHistoryEntity> findByUserId(UUID userId);
    List<SearchHistoryEntity> findBySearchTerm(String searchTerm);
}