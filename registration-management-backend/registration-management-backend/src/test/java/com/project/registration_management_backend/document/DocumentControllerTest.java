package com.project.registration_management_backend.document;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.registration_management_backend.document.controller.DocumentController;
import com.project.registration_management_backend.document.dto.CompleteUploadRequest;
import com.project.registration_management_backend.document.dto.PresignRequest;
import com.project.registration_management_backend.document.dto.PresignResponse;
import com.project.registration_management_backend.document.entity.Document;
import com.project.registration_management_backend.document.service.DocumentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.HashMap;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DocumentControllerTest {
    
    private MockMvc mockMvc;
    private ObjectMapper objectMapper;
    
    @Mock
    private DocumentService documentService;
    
    @InjectMocks
    private DocumentController documentController;
    
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(documentController).build();
        objectMapper = new ObjectMapper();
    }
    
    @Test
    void testGeneratePresignedUrl() throws Exception {
        // Given
        PresignRequest request = PresignRequest.builder()
                .applicationId("app-123")
                .docType("passport")
                .fileName("passport.pdf")
                .contentType("application/pdf")
                .size(1024L)
                .build();
        
        PresignResponse response = PresignResponse.builder()
                .url("http://localhost:9000/registration-documents/test.pdf?signature=xxx")
                .fields(new HashMap<>())
                .expiresAt(LocalDateTime.now().plusMinutes(60))
                .documentId("doc-123")
                .build();
        
        when(documentService.generatePresignedUrl(any(PresignRequest.class))).thenReturn(response);
        
        // When & Then
        mockMvc.perform(post("/api/v1/documents/presign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").exists())
                .andExpect(jsonPath("$.documentId").value("doc-123"));
    }
    
    @Test
    void testCompleteUpload() throws Exception {
        // Given
        CompleteUploadRequest request = CompleteUploadRequest.builder()
                .documentId("doc-123")
                .checksum("abc123")
                .build();
        
        Document document = Document.builder()
                .id("doc-123")
                .applicationId("app-123")
                .status(Document.DocumentStatus.READY)
                .build();
        
        when(documentService.completeUpload(any(CompleteUploadRequest.class))).thenReturn(document);
        
        // When & Then
        mockMvc.perform(post("/api/v1/documents/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("doc-123"))
                .andExpect(jsonPath("$.status").value("READY"));
    }
    
    @Test
    void testPresignWithMissingApplicationId() throws Exception {
        // Given
        PresignRequest request = PresignRequest.builder()
                .docType("passport")
                .fileName("passport.pdf")
                .build();
        
        // When & Then
        mockMvc.perform(post("/api/v1/documents/presign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
