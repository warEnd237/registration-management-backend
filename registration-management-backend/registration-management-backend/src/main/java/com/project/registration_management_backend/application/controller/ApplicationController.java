package com.project.registration_management_backend.application.controller;

import com.project.registration_management_backend.application.dto.ApplicationRequest;
import com.project.registration_management_backend.application.service.ApplicationService;
import com.project.registration_management_backend.workflow.entity.Application;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/applications")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class ApplicationController {
    
    private final ApplicationService applicationService;
    
    /**
     * Submit a new application
     */
    @PostMapping("/submit")
    public ResponseEntity<?> submitApplication(@Valid @RequestBody ApplicationRequest request) {
        log.info("Submitting new application for: {}", request.getEmail());
        
        try {
            Application application = applicationService.submitApplication(request);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of(
                        "message", "Application submitted successfully",
                        "applicationId", application.getId(),
                        "status", application.getStatus()
                    ));
        } catch (Exception e) {
            log.error("Error submitting application", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to submit application: " + e.getMessage()));
        }
    }
    
    /**
     * Get application status by ID
     */
    @GetMapping("/{id}/status")
    public ResponseEntity<?> getApplicationStatus(@PathVariable String id) {
        log.info("Getting status for application: {}", id);
        
        try {
            Application application = applicationService.getApplicationById(id);
            return ResponseEntity.ok(Map.of(
                "applicationId", application.getId(),
                "status", application.getStatus(),
                "applicantName", application.getApplicantName(),
                "createdAt", application.getCreatedAt(),
                "updatedAt", application.getUpdatedAt()
            ));
        } catch (Exception e) {
            log.error("Error getting application status", e);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Application not found"));
        }
    }
    
    /**
     * Update application data
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateApplication(
            @PathVariable String id, 
            @Valid @RequestBody ApplicationRequest request) {
        log.info("Updating application: {}", id);
        
        try {
            Application application = applicationService.updateApplication(id, request);
            return ResponseEntity.ok(Map.of(
                "message", "Application updated successfully",
                "applicationId", application.getId(),
                "status", application.getStatus()
            ));
        } catch (Exception e) {
            log.error("Error updating application", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to update application: " + e.getMessage()));
        }
    }
}
