package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.DocumentLinkEntity;
import com.r1tokk.backend.repositories.DocumentLinkRepo;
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
class DocumentLinkServiceTest {

    @Mock
    private DocumentLinkRepo documentLinkRepo;

    @InjectMocks
    private DocumentLinkService documentLinkService;

    @Test
    void incomingOutgoingAndCreateLinkWorkCorrectly() {
        DocumentLinkEntity link = DocumentLinkEntity.builder()
                .sourceDocId(1)
                .targetDocId(2)
                .linkType("REFERENCES")
                .build();

        when(documentLinkRepo.findByTargetDocId(2)).thenReturn(List.of(link));
        when(documentLinkRepo.findBySourceDocId(1)).thenReturn(List.of(link));

        assertEquals(1, documentLinkService.getIncomingLinks(2).size());
        assertEquals(1, documentLinkService.getOutgoingLinks(1).size());

        documentLinkService.createLink(1, 2, "REFERENCES");
        ArgumentCaptor<DocumentLinkEntity> captor = ArgumentCaptor.forClass(DocumentLinkEntity.class);
        verify(documentLinkRepo).save(captor.capture());
        assertEquals(1, captor.getValue().getSourceDocId());
        assertEquals(2, captor.getValue().getTargetDocId());
        assertEquals("REFERENCES", captor.getValue().getLinkType());
    }
}
