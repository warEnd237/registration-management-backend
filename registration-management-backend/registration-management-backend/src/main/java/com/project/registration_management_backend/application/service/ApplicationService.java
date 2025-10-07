package com.project.registration_management_backend.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.registration_management_backend.application.dto.ApplicationRequest;
import com.project.registration_management_backend.workflow.entity.Application;
import com.project.registration_management_backend.workflow.repository.ApplicationRepository;
import com.project.registration_management_backend.workflow.service.PrioritizationService;
import com.project.registration_management_backend.email.service.EmailService;
import com.project.registration_management_backend.email.model.EmailRequest;
import com.project.registration_management_backend.email.model.EmailTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ApplicationService {
    
    private final ApplicationRepository applicationRepository;
    private final PrioritizationService prioritizationService;
    private final EmailService emailService;
    private final ObjectMapper objectMapper;
    
    /**
     * Submit a new application
     */
    public Application submitApplication(ApplicationRequest request) {
        log.info("Processing application submission for: {}", request.getEmail());
        
        // Create application entity
        Application application = Application.builder()
                .id(generateApplicationId())
                .applicantName(request.getFullName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .status(Application.ApplicationStatus.PENDING)
                .isUrgent(request.getIsUrgent() != null ? request.getIsUrgent() : false)
                .fieldsCompleted(calculateFieldsCompleted(request))
                .totalFields(getTotalFields())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        
        // Store detailed application data as JSON
        try {
            Map<String, Object> applicationData = buildApplicationData(request);
            application.setApplicationData(objectMapper.writeValueAsString(applicationData));
        } catch (Exception e) {
            log.error("Error serializing application data", e);
            throw new RuntimeException("Failed to process application data", e);
        }
        
        // Save application
        application = applicationRepository.save(application);
        
        // Calculate priority score
        prioritizationService.calculatePriorityScore(application.getId());
        
        // Send confirmation email (async)
        try {
            sendConfirmationEmail(application, request);
        } catch (Exception e) {
            log.error("Failed to send confirmation email for application: {}", application.getId(), e);
            // Don't fail the application submission if email fails
        }
        
        log.info("Application submitted successfully with ID: {}", application.getId());
        return application;
    }
    
    /**
     * Update existing application
     */
    public Application updateApplication(String id, ApplicationRequest request) {
        log.info("Updating application: {}", id);
        
        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Application not found: " + id));
        
        // Update basic fields
        application.setApplicantName(request.getFullName());
        application.setEmail(request.getEmail());
        application.setPhone(request.getPhone());
        application.setIsUrgent(request.getIsUrgent() != null ? request.getIsUrgent() : false);
        application.setFieldsCompleted(calculateFieldsCompleted(request));
        application.setUpdatedAt(LocalDateTime.now());
        
        // Update detailed application data
        try {
            Map<String, Object> applicationData = buildApplicationData(request);
            application.setApplicationData(objectMapper.writeValueAsString(applicationData));
        } catch (Exception e) {
            log.error("Error serializing updated application data", e);
            throw new RuntimeException("Failed to process updated application data", e);
        }
        
        // Save and recalculate priority
        application = applicationRepository.save(application);
        prioritizationService.calculatePriorityScore(application.getId());
        
        return application;
    }
    
    /**
     * Get application by ID
     */
    public Application getApplicationById(String id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Application not found: " + id));
    }
    
    private String generateApplicationId() {
        // Generate a readable application ID
        String timestamp = String.valueOf(System.currentTimeMillis()).substring(8);
        String uuid = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return "APP-" + timestamp + "-" + uuid;
    }
    
    private int calculateFieldsCompleted(ApplicationRequest request) {
        int completed = 0;
        
        // Personal Information (8 fields)
        if (request.getFullName() != null && !request.getFullName().trim().isEmpty()) completed++;
        if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) completed++;
        if (request.getPhone() != null && !request.getPhone().trim().isEmpty()) completed++;
        if (request.getDateOfBirth() != null) completed++;
        if (request.getAddress() != null && !request.getAddress().trim().isEmpty()) completed++;
        if (request.getCity() != null && !request.getCity().trim().isEmpty()) completed++;
        if (request.getCountry() != null && !request.getCountry().trim().isEmpty()) completed++;
        if (request.getPostalCode() != null && !request.getPostalCode().trim().isEmpty()) completed++;
        
        // Academic Background (5 fields)
        if (request.getEducationLevel() != null && !request.getEducationLevel().trim().isEmpty()) completed++;
        if (request.getInstitution() != null && !request.getInstitution().trim().isEmpty()) completed++;
        if (request.getFieldOfStudy() != null && !request.getFieldOfStudy().trim().isEmpty()) completed++;
        if (request.getGraduationYear() != null) completed++;
        if (request.getGpa() != null) completed++;
        
        // Program Information (3 fields)
        if (request.getProgramType() != null && !request.getProgramType().trim().isEmpty()) completed++;
        if (request.getSpecialization() != null && !request.getSpecialization().trim().isEmpty()) completed++;
        if (request.getPreferredStartDate() != null) completed++;
        
        // Additional Information (4 fields)
        if (request.getPersonalStatement() != null && !request.getPersonalStatement().trim().isEmpty()) completed++;
        if (request.getWorkExperience() != null && !request.getWorkExperience().trim().isEmpty()) completed++;
        if (request.getHasScholarship() != null) completed++;
        
        // Documents (4 fields)
        if (request.getTranscriptDocumentId() != null && !request.getTranscriptDocumentId().trim().isEmpty()) completed++;
        if (request.getCvDocumentId() != null && !request.getCvDocumentId().trim().isEmpty()) completed++;
        if (request.getMotivationLetterDocumentId() != null && !request.getMotivationLetterDocumentId().trim().isEmpty()) completed++;
        if (request.getRecommendationLetterDocumentId() != null && !request.getRecommendationLetterDocumentId().trim().isEmpty()) completed++;
        
        return completed;
    }
    
    private int getTotalFields() {
        return 24; // Total number of fields in the application
    }
    
    private Map<String, Object> buildApplicationData(ApplicationRequest request) {
        Map<String, Object> data = new HashMap<>();
        
        // Personal Information
        data.put("personalInfo", Map.of(
            "fullName", request.getFullName() != null ? request.getFullName() : "",
            "email", request.getEmail() != null ? request.getEmail() : "",
            "phone", request.getPhone() != null ? request.getPhone() : "",
            "dateOfBirth", request.getDateOfBirth() != null ? request.getDateOfBirth().toString() : "",
            "address", request.getAddress() != null ? request.getAddress() : "",
            "city", request.getCity() != null ? request.getCity() : "",
            "country", request.getCountry() != null ? request.getCountry() : "",
            "postalCode", request.getPostalCode() != null ? request.getPostalCode() : ""
        ));
        
        // Academic Background
        data.put("academicBackground", Map.of(
            "educationLevel", request.getEducationLevel() != null ? request.getEducationLevel() : "",
            "institution", request.getInstitution() != null ? request.getInstitution() : "",
            "fieldOfStudy", request.getFieldOfStudy() != null ? request.getFieldOfStudy() : "",
            "graduationYear", request.getGraduationYear() != null ? request.getGraduationYear() : 0,
            "gpa", request.getGpa() != null ? request.getGpa() : 0.0
        ));
        
        // Program Information
        data.put("programInfo", Map.of(
            "programType", request.getProgramType() != null ? request.getProgramType() : "",
            "specialization", request.getSpecialization() != null ? request.getSpecialization() : "",
            "preferredStartDate", request.getPreferredStartDate() != null ? request.getPreferredStartDate().toString() : ""
        ));
        
        // Additional Information
        data.put("additionalInfo", Map.of(
            "personalStatement", request.getPersonalStatement() != null ? request.getPersonalStatement() : "",
            "workExperience", request.getWorkExperience() != null ? request.getWorkExperience() : "",
            "hasScholarship", request.getHasScholarship() != null ? request.getHasScholarship() : false
        ));
        
        // Document References
        data.put("documents", Map.of(
            "transcriptDocumentId", request.getTranscriptDocumentId() != null ? request.getTranscriptDocumentId() : "",
            "cvDocumentId", request.getCvDocumentId() != null ? request.getCvDocumentId() : "",
            "motivationLetterDocumentId", request.getMotivationLetterDocumentId() != null ? request.getMotivationLetterDocumentId() : "",
            "recommendationLetterDocumentId", request.getRecommendationLetterDocumentId() != null ? request.getRecommendationLetterDocumentId() : ""
        ));
        
        // Additional metadata
        if (request.getAdditionalData() != null) {
            data.put("additionalData", request.getAdditionalData());
        }
        
        return data;
    }
    
    private void sendConfirmationEmail(Application application, ApplicationRequest request) {
        try {
            Map<String, Object> templateData = new HashMap<>();
            templateData.put("applicantName", request.getFullName());
            templateData.put("applicationId", application.getId());
            templateData.put("status", application.getStatus());
            templateData.put("submittedDate", application.getCreatedAt());
            templateData.put("fieldsCompleted", application.getFieldsCompleted());
            templateData.put("totalFields", application.getTotalFields());
            
            EmailRequest emailRequest = EmailRequest.builder()
                    .to(request.getEmail())
                    .subject("Application Submitted Successfully - " + application.getId())
                    .templateType(EmailTemplate.APPLICATION_CONFIRMATION)
                    .variables(templateData)
                    .priority(2)
                    .build();
            
            emailService.sendEmail(emailRequest);
        } catch (Exception e) {
            log.error("Failed to send confirmation email", e);
        }
    }
}
