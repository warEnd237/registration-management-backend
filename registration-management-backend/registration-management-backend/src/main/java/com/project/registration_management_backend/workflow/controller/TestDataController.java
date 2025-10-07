package com.project.registration_management_backend.workflow.controller;

import com.project.registration_management_backend.workflow.entity.Application;
import com.project.registration_management_backend.workflow.repository.ApplicationRepository;
import com.project.registration_management_backend.workflow.service.PrioritizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/v1/test")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class TestDataController {
    
    private final ApplicationRepository applicationRepository;
    private final PrioritizationService prioritizationService;
    
    @PostMapping("/create-mock-data")
    public ResponseEntity<String> createMockData() {
        // Clear existing data
        applicationRepository.deleteAll();
        
        // Create mock applications
        List<Application> applications = Arrays.asList(
            Application.builder()
                .id("app-001")
                .applicantName("John Doe")
                .email("john@example.com")
                .phone("+1234567890")
                .status(Application.ApplicationStatus.PENDING)
                .isUrgent(false)
                .fieldsCompleted(8)
                .totalFields(10)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build(),
            
            Application.builder()
                .id("app-002")
                .applicantName("Jane Smith")
                .email("jane@example.com")
                .phone("+0987654321")
                .status(Application.ApplicationStatus.PENDING)
                .isUrgent(true)
                .fieldsCompleted(9)
                .totalFields(10)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build(),
            
            Application.builder()
                .id("app-003")
                .applicantName("Bob Johnson")
                .email("bob@example.com")
                .phone("+1122334455")
                .status(Application.ApplicationStatus.IN_REVIEW)
                .assignedAgent("agent1")
                .isUrgent(false)
                .fieldsCompleted(7)
                .totalFields(10)
                .createdAt(LocalDateTime.now().minusDays(2))
                .updatedAt(LocalDateTime.now())
                .build(),
            
            Application.builder()
                .id("app-004")
                .applicantName("Alice Brown")
                .email("alice@example.com")
                .phone("+5566778899")
                .status(Application.ApplicationStatus.PENDING)
                .isUrgent(false)
                .fieldsCompleted(5)
                .totalFields(10)
                .createdAt(LocalDateTime.now().minusDays(5))
                .updatedAt(LocalDateTime.now())
                .build(),
            
            Application.builder()
                .id("app-005")
                .applicantName("Charlie Wilson")
                .email("charlie@example.com")
                .phone("+9988776655")
                .status(Application.ApplicationStatus.ACCEPTED)
                .assignedAgent("agent2")
                .isUrgent(true)
                .fieldsCompleted(10)
                .totalFields(10)
                .createdAt(LocalDateTime.now().minusDays(1))
                .updatedAt(LocalDateTime.now())
                .build()
        );
        
        // Save applications
        applicationRepository.saveAll(applications);
        
        // Calculate priority scores for all applications
        for (Application app : applications) {
            prioritizationService.calculatePriorityScore(app.getId());
        }
        
        return ResponseEntity.ok("Created 5 mock applications with calculated priority scores");
    }
    
    @GetMapping("/applications/count")
    public ResponseEntity<Long> getApplicationCount() {
        return ResponseEntity.ok(applicationRepository.count());
    }
}
