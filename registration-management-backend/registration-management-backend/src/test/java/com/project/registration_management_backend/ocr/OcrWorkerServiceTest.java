package com.project.registration_management_backend.ocr;

import com.project.registration_management_backend.document.entity.Document;
import com.project.registration_management_backend.document.repository.DocumentRepository;
import com.project.registration_management_backend.ocr.dto.OcrJobMessage;
import com.project.registration_management_backend.ocr.service.OcrWorkerService;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OcrWorkerServiceTest {
    
    @Mock
    private DocumentRepository documentRepository;
    
    @Mock
    private MinioClient minioClient;
    
    @Mock
    private RabbitTemplate rabbitTemplate;
    
    @InjectMocks
    private OcrWorkerService ocrWorkerService;
    
    private Document testDocument;
    private OcrJobMessage testMessage;
    
    @BeforeEach
    void setUp() {
        // Set properties
        ReflectionTestUtils.setField(ocrWorkerService, "bucketName", "test-bucket");
        ReflectionTestUtils.setField(ocrWorkerService, "confidenceThreshold", 0.75f);
        ReflectionTestUtils.setField(ocrWorkerService, "tesseractEnabled", false); // Disable for testing
        
        // Create test document
        testDocument = Document.builder()
                .id("doc-123")
                .applicationId("app-123")
                .s3Key("test/document.pdf")
                .contentType("application/pdf")
                .status(Document.DocumentStatus.READY)
                .build();
        
        // Create test message
        testMessage = OcrJobMessage.builder()
                .documentId("doc-123")
                .s3Key("test/document.pdf")
                .attempt(1)
                .timestamp(System.currentTimeMillis())
                .build();
    }
    
    @Test
    void testProcessOcrJob_Success() throws Exception {
        // Given
        when(documentRepository.findById("doc-123")).thenReturn(Optional.of(testDocument));
        
        // Mock MinIO download
        String mockFileContent = "Test document content";
        InputStream mockStream = new ByteArrayInputStream(mockFileContent.getBytes(StandardCharsets.UTF_8));
        GetObjectResponse mockResponse = mock(GetObjectResponse.class);
        when(mockResponse.read()).thenReturn(mockStream.read());
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(mockResponse);
        
        // When
        ocrWorkerService.processOcrJob(testMessage);
        
        // Then
        verify(documentRepository, times(1)).findById("doc-123");
        verify(documentRepository, times(1)).save(any(Document.class));
        
        // Verify document was updated
        verify(documentRepository).save(argThat(doc -> {
            assertNotNull(doc.getOcrText());
            assertNotNull(doc.getOcrConfidence());
            return true;
        }));
    }
    
    @Test
    void testProcessOcrJob_DocumentNotFound() {
        // Given
        when(documentRepository.findById("doc-123")).thenReturn(Optional.empty());
        
        // When
        ocrWorkerService.processOcrJob(testMessage);
        
        // Then
        verify(documentRepository, times(1)).findById("doc-123");
        verify(rabbitTemplate, times(1)).convertAndSend(anyString(), any(OcrJobMessage.class));
    }
    
    @Test
    void testProcessOcrJob_MaxRetriesExceeded() {
        // Given
        testMessage.setAttempt(5);
        when(documentRepository.findById("doc-123")).thenReturn(Optional.empty());
        
        // When
        ocrWorkerService.processOcrJob(testMessage);
        
        // Then
        verify(documentRepository, atLeast(1)).findById("doc-123");
        verify(rabbitTemplate, never()).convertAndSend(anyString(), any(OcrJobMessage.class));
    }
    
    @Test
    void testProcessOcrJob_WithStubOcr() throws Exception {
        // Given
        when(documentRepository.findById("doc-123")).thenReturn(Optional.of(testDocument));
        
        // Mock MinIO download
        String mockFileContent = "Test document content";
        InputStream mockStream = new ByteArrayInputStream(mockFileContent.getBytes(StandardCharsets.UTF_8));
        GetObjectResponse mockResponse = mock(GetObjectResponse.class);
        when(mockResponse.read()).thenReturn(mockStream.read());
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(mockResponse);
        
        // When
        ocrWorkerService.processOcrJob(testMessage);
        
        // Then
        verify(documentRepository).save(argThat(doc -> {
            // Verify stub OCR text contains expected content
            assertNotNull(doc.getOcrText());
            assert doc.getOcrText().contains("PASSPORT");
            assert doc.getOcrText().contains("SMITH");
            assert doc.getOcrText().contains("JOHN ROBERT");
            assert doc.getOcrConfidence() > 0;
            return true;
        }));
    }
    
    @Test
    void testIdempotencyCheck() {
        // Given
        when(documentRepository.findById("doc-123")).thenReturn(Optional.of(testDocument));
        
        // When - process same message twice
        ocrWorkerService.processOcrJob(testMessage);
        ocrWorkerService.processOcrJob(testMessage);
        
        // Then - should only process once
        verify(documentRepository, times(1)).findById("doc-123");
    }
    
    @Test
    void testRetryWithBackoff() {
        // Given
        testMessage.setAttempt(2);
        when(documentRepository.findById("doc-123")).thenReturn(Optional.empty());
        
        // When
        long startTime = System.currentTimeMillis();
        ocrWorkerService.processOcrJob(testMessage);
        long endTime = System.currentTimeMillis();
        
        // Then - verify retry message sent with incremented attempt
        verify(rabbitTemplate).convertAndSend(eq("ocr_jobs"), argThat((OcrJobMessage msg) -> 
            msg.getAttempt() == 3 && msg.getDocumentId().equals("doc-123")
        ));
    }
}
