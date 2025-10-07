package com.project.registration_management_backend.workflow;

import com.project.registration_management_backend.document.entity.Document;
import com.project.registration_management_backend.document.repository.DocumentRepository;
import com.project.registration_management_backend.workflow.entity.Application;
import com.project.registration_management_backend.workflow.repository.ApplicationRepository;
import com.project.registration_management_backend.workflow.service.PrioritizationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PrioritizationServiceTest {
    
    @Mock
    private ApplicationRepository applicationRepository;
    
    @Mock
    private DocumentRepository documentRepository;
    
    @InjectMocks
    private PrioritizationService prioritizationService;
    
    private Application testApplication;
    
    @BeforeEach
    void setUp() {
        testApplication = Application.builder()
                .id("app-123")
                .applicantName("John Doe")
                .email("john@example.com")
                .status(Application.ApplicationStatus.PENDING)
                .isUrgent(false)
                .fieldsCompleted(7)
                .totalFields(10)
                .createdAt(LocalDateTime.now().minusDays(3))
                .updatedAt(LocalDateTime.now())
                .build();
    }
    
    @Test
    void testCalculatePriorityScore_NormalCase() {
        // Given
        when(applicationRepository.findById("app-123")).thenReturn(Optional.of(testApplication));
        
        List<Document> documents = Arrays.asList(
                Document.builder()
                        .id("doc-1")
                        .applicationId("app-123")
                        .ocrConfidence(0.85f)
                        .build(),
                Document.builder()
                        .id("doc-2")
                        .applicationId("app-123")
                        .ocrConfidence(0.90f)
                        .build()
        );
        when(documentRepository.findByApplicationId("app-123")).thenReturn(documents);
        
        // When
        float score = prioritizationService.calculatePriorityScore("app-123");
        
        // Then
        // Expected calculation:
        // completeness = 7/10 = 0.7
        // ocr_confidence = (0.85 + 0.90) / 2 = 0.875
        // recency = 1/(1 + 3/7) ≈ 0.7
        // urgency = 0
        // score = 0.4*0.7 + 0.3*0.875 + 0.2*0.7 + 0.1*0 = 0.28 + 0.2625 + 0.14 + 0 = 0.6825
        
        assertTrue(score > 0.6f && score < 0.7f, "Score should be around 0.68");
        verify(applicationRepository, times(1)).save(any(Application.class));
    }
    
    @Test
    void testCalculatePriorityScore_UrgentApplication() {
        // Given - Urgent application
        testApplication.setIsUrgent(true);
        when(applicationRepository.findById("app-123")).thenReturn(Optional.of(testApplication));
        when(documentRepository.findByApplicationId("app-123")).thenReturn(List.of());
        
        // When
        float score = prioritizationService.calculatePriorityScore("app-123");
        
        // Then - Score should be higher due to urgency
        // completeness = 0.7, ocr = 0, recency ≈ 0.7, urgency = 1
        // score = 0.4*0.7 + 0.3*0 + 0.2*0.7 + 0.1*1 = 0.28 + 0 + 0.14 + 0.1 = 0.52
        assertTrue(score > 0.5f && score < 0.55f, "Urgent application should have higher score");
    }
    
    @Test
    void testCalculatePriorityScore_CompleteApplication() {
        // Given - Fully complete application
        testApplication.setFieldsCompleted(10);
        testApplication.setTotalFields(10);
        when(applicationRepository.findById("app-123")).thenReturn(Optional.of(testApplication));
        
        List<Document> documents = Arrays.asList(
                Document.builder()
                        .id("doc-1")
                        .applicationId("app-123")
                        .ocrConfidence(1.0f)
                        .build()
        );
        when(documentRepository.findByApplicationId("app-123")).thenReturn(documents);
        
        // When
        float score = prioritizationService.calculatePriorityScore("app-123");
        
        // Then
        // completeness = 1.0, ocr = 1.0, recency ≈ 0.7, urgency = 0
        // score = 0.4*1.0 + 0.3*1.0 + 0.2*0.7 + 0.1*0 = 0.4 + 0.3 + 0.14 + 0 = 0.84
        assertTrue(score > 0.8f && score < 0.9f, "Complete application should have high score");
    }
    
    @Test
    void testCalculatePriorityScore_OldApplication() {
        // Given - Very old application (30 days)
        testApplication.setCreatedAt(LocalDateTime.now().minusDays(30));
        when(applicationRepository.findById("app-123")).thenReturn(Optional.of(testApplication));
        when(documentRepository.findByApplicationId("app-123")).thenReturn(List.of());
        
        // When
        float score = prioritizationService.calculatePriorityScore("app-123");
        
        // Then
        // recency = 1/(1 + 30/7) = 1/5.28 ≈ 0.19
        // Lower recency should result in lower overall score
        assertTrue(score < 0.5f, "Old application should have lower score");
    }
    
    @Test
    void testCalculatePriorityScore_NoDocuments() {
        // Given - Application with no documents
        when(applicationRepository.findById("app-123")).thenReturn(Optional.of(testApplication));
        when(documentRepository.findByApplicationId("app-123")).thenReturn(List.of());
        
        // When
        float score = prioritizationService.calculatePriorityScore("app-123");
        
        // Then
        // OCR confidence should be 0 when no documents
        assertNotNull(score);
        verify(documentRepository, times(1)).findByApplicationId("app-123");
    }
    
    @Test
    void testAssignToAgent_EvenDistribution() {
        // Given
        when(applicationRepository.findById("app-123")).thenReturn(Optional.of(testApplication));
        
        List<Object[]> agentLoads = Arrays.asList(
                new Object[]{"agent1", 5L},
                new Object[]{"agent2", 5L},
                new Object[]{"agent3", 10L},
                new Object[]{"agent4", 2L}  // Lowest load
        );
        when(applicationRepository.getAgentLoadDistribution()).thenReturn(agentLoads);
        
        // When
        String assignedAgent = prioritizationService.assignToAgent("app-123");
        
        // Then
        assertNotNull(assignedAgent);
        // Should prefer agent4 with lowest load, but there's randomness
        verify(applicationRepository, times(1)).save(any(Application.class));
    }
    
    @Test
    void testAssignToAgent_NewApplication() {
        // Given - Application not yet assigned
        testApplication.setAssignedAgent(null);
        when(applicationRepository.findById("app-123")).thenReturn(Optional.of(testApplication));
        when(applicationRepository.getAgentLoadDistribution()).thenReturn(List.of());
        
        // When
        String assignedAgent = prioritizationService.assignToAgent("app-123");
        
        // Then
        assertNotNull(assignedAgent);
        assertTrue(List.of("agent1", "agent2", "agent3", "agent4").contains(assignedAgent));
    }
    
    @Test
    void testRecalculateAllScores() {
        // Given
        List<Application> applications = Arrays.asList(
                testApplication,
                Application.builder()
                        .id("app-456")
                        .applicantName("Jane Doe")
                        .status(Application.ApplicationStatus.PENDING)
                        .isUrgent(true)
                        .fieldsCompleted(5)
                        .totalFields(10)
                        .createdAt(LocalDateTime.now())
                        .build()
        );
        
        when(applicationRepository.findByStatusInOrderByPriorityScoreDesc(any(), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(applications));
        when(applicationRepository.findById(anyString())).thenReturn(Optional.of(testApplication));
        when(documentRepository.findByApplicationId(anyString())).thenReturn(List.of());
        
        // When
        prioritizationService.recalculateAllScores();
        
        // Then
        verify(applicationRepository, atLeast(2)).save(any(Application.class));
    }
    
    @Test
    void testCalculatePriorityScore_EdgeCases() {
        // Test with null fields
        testApplication.setFieldsCompleted(null);
        testApplication.setTotalFields(null);
        testApplication.setIsUrgent(null);
        testApplication.setCreatedAt(null);
        
        when(applicationRepository.findById("app-123")).thenReturn(Optional.of(testApplication));
        when(documentRepository.findByApplicationId("app-123")).thenReturn(List.of());
        
        // When
        float score = prioritizationService.calculatePriorityScore("app-123");
        
        // Then - Should handle nulls gracefully
        assertTrue(score >= 0 && score <= 1, "Score should be between 0 and 1");
    }
}
