package com.project.registration_management_backend.workflow.service;

import com.project.registration_management_backend.document.entity.Document;
import com.project.registration_management_backend.document.repository.DocumentRepository;
import com.project.registration_management_backend.workflow.entity.Application;
import com.project.registration_management_backend.workflow.repository.ApplicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PrioritizationService {
    
    private final ApplicationRepository applicationRepository;
    private final DocumentRepository documentRepository;
    private final Random random = new Random();
    
    /**
     * Calculate priority score for an application
     * Formula: score = 0.4*completeness + 0.3*normalized_ocr_conf + 0.2*recency_score + 0.1*urgency_flag
     */
    @Transactional
    public float calculatePriorityScore(String applicationId) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new RuntimeException("Application not found: " + applicationId));
        
        // Calculate completeness (0 to 1)
        float completeness = calculateCompleteness(application);
        
        // Calculate normalized OCR confidence (0 to 1)
        float normalizedOcrConfidence = calculateNormalizedOcrConfidence(applicationId);
        
        // Calculate recency score (0 to 1)
        float recencyScore = calculateRecencyScore(application.getCreatedAt());
        
        // Get urgency flag (0 or 1)
        float urgencyFlag = application.getIsUrgent() ? 1.0f : 0.0f;
        
        // Calculate final score
        float score = 0.4f * completeness + 
                     0.3f * normalizedOcrConfidence + 
                     0.2f * recencyScore + 
                     0.1f * urgencyFlag;
        
        // Update application with calculated score
        application.setPriorityScore(score);
        applicationRepository.save(application);
        
        log.info("Calculated priority score for application {}: {} (completeness: {}, ocr: {}, recency: {}, urgent: {})",
                applicationId, score, completeness, normalizedOcrConfidence, recencyScore, urgencyFlag);
        
        return score;
    }
    
    /**
     * Calculate completeness as fields_present / required_fields
     */
    private float calculateCompleteness(Application application) {
        if (application.getTotalFields() == null || application.getTotalFields() == 0) {
            return 0.0f;
        }
        
        int fieldsCompleted = application.getFieldsCompleted() != null ? application.getFieldsCompleted() : 0;
        return (float) fieldsCompleted / application.getTotalFields();
    }
    
    /**
     * Calculate normalized OCR confidence from associated documents
     */
    private float calculateNormalizedOcrConfidence(String applicationId) {
        List<Document> documents = documentRepository.findByApplicationId(applicationId);
        
        if (documents.isEmpty()) {
            return 0.0f;
        }
        
        // Calculate average OCR confidence
        double avgConfidence = documents.stream()
                .filter(doc -> doc.getOcrConfidence() != null)
                .mapToDouble(Document::getOcrConfidence)
                .average()
                .orElse(0.0);
        
        // Normalize to 0-1 range (assuming OCR confidence is already 0-1)
        return (float) Math.min(1.0, Math.max(0.0, avgConfidence));
    }
    
    /**
     * Calculate recency score: 1/(1 + days_since_submission/7)
     */
    private float calculateRecencyScore(LocalDateTime createdAt) {
        if (createdAt == null) {
            return 0.0f;
        }
        
        long daysSinceSubmission = ChronoUnit.DAYS.between(createdAt, LocalDateTime.now());
        return 1.0f / (1.0f + daysSinceSubmission / 7.0f);
    }
    
    /**
     * Assign application to an agent using weighted random assignment based on agent load
     */
    @Transactional
    public String assignToAgent(String applicationId) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new RuntimeException("Application not found: " + applicationId));
        
        // Get agent load distribution
        List<Object[]> agentLoads = applicationRepository.getAgentLoadDistribution();
        
        // Get list of available agents (for demo, using hardcoded list)
        List<String> availableAgents = List.of("agent1", "agent2", "agent3", "agent4");
        
        // Create map of agent loads
        Map<String, Long> agentLoadMap = agentLoads.stream()
                .collect(Collectors.toMap(
                        row -> (String) row[0],
                        row -> (Long) row[1]
                ));
        
        // Find agent with minimum load
        String selectedAgent = null;
        long minLoad = Long.MAX_VALUE;
        
        for (String agent : availableAgents) {
            long load = agentLoadMap.getOrDefault(agent, 0L);
            
            // Add some randomness for equal loads
            if (load < minLoad || (load == minLoad && random.nextBoolean())) {
                minLoad = load;
                selectedAgent = agent;
            }
        }
        
        // If no agent found, select random from available
        if (selectedAgent == null && !availableAgents.isEmpty()) {
            selectedAgent = availableAgents.get(random.nextInt(availableAgents.size()));
        }
        
        // Assign to agent
        if (selectedAgent != null) {
            application.setAssignedAgent(selectedAgent);
            application.setStatus(Application.ApplicationStatus.IN_REVIEW);
            applicationRepository.save(application);
            
            log.info("Assigned application {} to agent {} (current load: {})", 
                    applicationId, selectedAgent, minLoad);
        }
        
        return selectedAgent;
    }
    
    /**
     * Recalculate priority scores for all pending applications
     */
    @Transactional
    public void recalculateAllScores() {
        List<Application> pendingApplications = applicationRepository
                .findByStatusInOrderByPriorityScoreDesc(
                        List.of(Application.ApplicationStatus.PENDING, 
                               Application.ApplicationStatus.IN_REVIEW), 
                        null).getContent();
        
        for (Application app : pendingApplications) {
            calculatePriorityScore(app.getId());
        }
        
        log.info("Recalculated priority scores for {} applications", pendingApplications.size());
    }
}
