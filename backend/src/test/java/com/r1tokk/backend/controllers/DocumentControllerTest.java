package com.r1tokk.backend.controllers;

import com.r1tokk.backend.dto.CreateDocumentRequestDto;
import com.r1tokk.backend.entities.BlockEntity;
import com.r1tokk.backend.entities.DocumentEntity;
import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.entities.UserGroup;
import com.r1tokk.backend.exceptions.GlobalExceptionHandler;
import com.r1tokk.backend.services.DocumentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DocumentControllerTest {

    @Mock
    private DocumentService documentService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        mockMvc = MockMvcBuilders.standaloneSetup(new DocumentController(documentService))
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void documentEndpointsReturnExpectedData() throws Exception {
        DocumentEntity doc = DocumentEntity.builder().documentId(10).title("Indexes").build();
        BlockEntity block = BlockEntity.builder().blockId(1).documentId(10).blockType("TEXT").content("B-Tree").sortOrder(1).build();

        when(documentService.getDocumentById(10)).thenReturn(doc);
        when(documentService.getDocumentContent(10)).thenReturn(List.of(block));
        when(documentService.searchDocumentsByJsonMetadata("{\"status\":\"published\"}")).thenReturn(List.of(doc));
        when(documentService.searchDocumentsByJsonKey("status")).thenReturn(List.of(doc));

        mockMvc.perform(get("/api/v1/documents/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Indexes"));

        mockMvc.perform(get("/api/v1/documents/10/blocks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("B-Tree"));

        mockMvc.perform(get("/api/v1/documents/search-meta").param("json", "{\"status\":\"published\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].documentId").value(10));

        mockMvc.perform(get("/api/v1/documents/search-key").param("key", "status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].documentId").value(10));
    }

    @Test
    void createUpdateMyDocumentsAndByAuthorWorkProperly() throws Exception {
        mockMvc.perform(get("/api/v1/documents/my"))
                .andExpect(status().isUnauthorized());

        UUID authorId = UUID.randomUUID();
        UserEntity user = UserEntity.builder()
                .userId(authorId)
                .username("dmytro")
                .email("dmytro@example.com")
                .userGroup(UserGroup.USER)
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of())
        );

        DocumentEntity myDoc = DocumentEntity.builder()
                .documentId(42)
                .authorId(authorId)
                .title("Мій документ")
                .build();

        when(documentService.createDocument(any(CreateDocumentRequestDto.class), eq(authorId)))
                .thenReturn(myDoc);
        when(documentService.updateDocument(eq(42), any(CreateDocumentRequestDto.class), eq(user)))
                .thenReturn(myDoc);
        when(documentService.getDocumentsByAuthor(authorId)).thenReturn(List.of(myDoc));

        mockMvc.perform(post("/api/v1/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Мій документ\",\"blocks\":[{\"blockType\":\"H1\",\"content\":\"Заголовок\"}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documentId").value(42));

        mockMvc.perform(put("/api/v1/documents/42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Мій документ\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value(42));

        mockMvc.perform(get("/api/v1/documents/my"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].documentId").value(42));

        mockMvc.perform(get("/api/v1/documents/author/" + authorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].documentId").value(42));
    }
}
