package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.BlockEntity;
import com.r1tokk.backend.entities.SearchHistoryEntity;
import com.r1tokk.backend.repositories.BlockRepo;
import com.r1tokk.backend.repositories.SearchHistoryRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SearchService {

    private final BlockRepo blockRepo;
    private final SearchHistoryRepo searchHistoryRepo;

    @Transactional
    public List<BlockEntity> searchKnowledgeBase(String query, UUID userId) {
        // 1. Save to history (optimized for Hash index on search_term)
        SearchHistoryEntity history = SearchHistoryEntity.builder()
                .userId(userId)
                .searchTerm(query)
                .build();
        searchHistoryRepo.save(history);

        // 2. Format query for PostgreSQL to_tsquery (e.g., "spring & boot")
        String formattedQuery = query.trim().replaceAll("\\s+", " & ");

        // 3. Execute Full-Text Search (optimized for GIN index)
        return blockRepo.searchContentFullText(formattedQuery);
    }

    @Transactional(readOnly = true)
    public List<SearchHistoryEntity> getSearchHistory(String exactTerm) {
        return searchHistoryRepo.findBySearchTerm(exactTerm);
    }
}