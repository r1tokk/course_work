package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.BlockEntity;
import com.r1tokk.backend.entities.SearchHistoryEntity;
import com.r1tokk.backend.repositories.BlockRepo;
import com.r1tokk.backend.repositories.SearchHistoryRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    @Mock
    private BlockRepo blockRepo;

    @Mock
    private SearchHistoryRepo searchHistoryRepo;

    @InjectMocks
    private SearchService searchService;

    @Test
    void searchKnowledgeBaseSavesHistoryAndFormatsTsQuery() {
        UUID userId = UUID.randomUUID();
        BlockEntity matched = BlockEntity.builder().blockId(1).content("spring boot guide").build();
        when(blockRepo.searchContentFullText("spring & boot & guide")).thenReturn(List.of(matched));

        List<BlockEntity> results = searchService.searchKnowledgeBase("  spring   boot guide ", userId);

        assertEquals(1, results.size());
        ArgumentCaptor<SearchHistoryEntity> captor = ArgumentCaptor.forClass(SearchHistoryEntity.class);
        verify(searchHistoryRepo).save(captor.capture());
        assertEquals(userId, captor.getValue().getUserId());
        assertEquals("  spring   boot guide ", captor.getValue().getSearchTerm());
        verify(blockRepo).searchContentFullText("spring & boot & guide");
    }

    @Test
    void getSearchHistoryDelegatesToRepository() {
        SearchHistoryEntity entry = SearchHistoryEntity.builder().searchId(1L).searchTerm("PostgreSQL").build();
        when(searchHistoryRepo.findBySearchTerm("PostgreSQL")).thenReturn(List.of(entry));

        List<SearchHistoryEntity> history = searchService.getSearchHistory("PostgreSQL");
        assertEquals(1, history.size());
        assertEquals("PostgreSQL", history.get(0).getSearchTerm());
    }
}
