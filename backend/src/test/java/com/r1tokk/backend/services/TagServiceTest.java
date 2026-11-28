package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.DocumentTagEntity;
import com.r1tokk.backend.entities.TagEntity;
import com.r1tokk.backend.repositories.DocumentTagRepo;
import com.r1tokk.backend.repositories.TagRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TagServiceTest {

    @Mock
    private TagRepo tagRepo;

    @Mock
    private DocumentTagRepo documentTagRepo;

    @InjectMocks
    private TagService tagService;

    @Test
    void getAllGetForDocumentAndAssignTagWorkCorrectly() {
        TagEntity tag = TagEntity.builder().tagId(3).name("database").build();
        DocumentTagEntity docTag = DocumentTagEntity.builder().documentId(10).tagId(3).build();

        when(tagRepo.findAll()).thenReturn(List.of(tag));
        when(documentTagRepo.findByDocumentId(10)).thenReturn(List.of(docTag));

        assertEquals(1, tagService.getAllTags().size());
        assertEquals(1, tagService.getTagsForDocument(10).size());

        tagService.assignTagToDocument(10, 3);
        ArgumentCaptor<DocumentTagEntity> captor = ArgumentCaptor.forClass(DocumentTagEntity.class);
        verify(documentTagRepo).save(captor.capture());
        assertEquals(10, captor.getValue().getDocumentId());
        assertEquals(3, captor.getValue().getTagId());
    }
}
