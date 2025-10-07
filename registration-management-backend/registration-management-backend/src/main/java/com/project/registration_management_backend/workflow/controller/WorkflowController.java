package com.project.registration_management_backend.workflow.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.registration_management_backend.workflow.dto.ActionRequest;
import com.project.registration_management_backend.workflow.dto.ApplicationDto;
import com.project.registration_management_backend.workflow.entity.Application;
import com.project.registration_management_backend.workflow.entity.AuditLog;
import com.project.registration_management_backend.workflow.repository.ApplicationRepository;
import com.project.registration_management_backend.workflow.repository.AuditLogRepository;
import com.project.registration_management_backend.workflow.service.PrioritizationService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class WorkflowController {
    
    private final ApplicationRepository applicationRepository;
    private final AuditLogRepository auditLogRepository;
    private final PrioritizationService prioritizationService;
    private final ObjectMapper objectMapper;
    
    /**
     * Get paged list of applications sorted by priority score
     */
    @GetMapping("/inbox")
    public ResponseEntity<Page<ApplicationDto>> getInbox(
            @RequestParam(defaultValue = "PENDING") String status,
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(defaultValue = "0") int page) {
        
        log.info("Fetching inbox for status: {}, page: {}, limit: {}", status, page, limit);
        
        Pageable pageable = PageRequest.of(page, limit, Sort.by(Sort.Direction.DESC, "priorityScore"));
        
        Page<Application> applications;
        if ("ALL".equals(status)) {
            applications = applicationRepository.findAll(pageable);
        } else {
            try {
                Application.ApplicationStatus appStatus = Application.ApplicationStatus.valueOf(status.toUpperCase());
                applications = applicationRepository.findByStatusOrderByPriorityScoreDesc(appStatus, pageable);
            } catch (IllegalArgumentException e) {
                log.error("Invalid status: {}", status);
                applications = applicationRepository.findByStatusOrderByPriorityScoreDesc(
                        Application.ApplicationStatus.PENDING, pageable);
            }
        }
        
        // Convert to DTOs
        Page<ApplicationDto> dtoPage = applications.map(this::convertToDto);
        
        return ResponseEntity.ok(dtoPage);
    }
    
    /**
     * Claim an application (assign to current agent)
     */
    @PostMapping("/applications/{id}/claim")
    @Transactional
    public ResponseEntity<ApplicationDto> claimApplication(
            @PathVariable String id,
            @RequestHeader(value = "X-Agent-Id", defaultValue = "agent1") String agentId) {
        
        log.info("Agent {} claiming application {}", agentId, id);
        
        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Application not found: " + id));
        
        // Check if already assigned
        if (application.getAssignedAgent() != null && !application.getAssignedAgent().equals(agentId)) {
            log.warn("Application {} already assigned to {}", id, application.getAssignedAgent());
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(convertToDto(application));
        }
        
        // Assign to agent
        application.setAssignedAgent(agentId);
        application.setStatus(Application.ApplicationStatus.IN_REVIEW);
        applicationRepository.save(application);
        
        // Create audit log
        createAuditLog(agentId, "CLAIM", "APPLICATION", id, 
                Map.of("previousAgent", application.getAssignedAgent() != null ? application.getAssignedAgent() : "none"));
        
        return ResponseEntity.ok(convertToDto(application));
    }
    
    /**
     * Perform action on application (accept, reject, request_info)
     */
    @PostMapping("/applications/{id}/action")
    @Transactional
    public ResponseEntity<ApplicationDto> performAction(
            @PathVariable String id,
            @RequestBody ActionRequest request,
            @RequestHeader(value = "X-Agent-Id", defaultValue = "agent1") String agentId) {
        
        log.info("Agent {} performing action {} on application {}", agentId, request.getAction(), id);
        
        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Application not found: " + id));
        
        // Validate agent assignment
        if (!agentId.equals(application.getAssignedAgent())) {
            log.warn("Agent {} not assigned to application {}", agentId, id);
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        
        // Update status based on action
        String previousStatus = application.getStatus().toString();
        switch (request.getAction().toLowerCase()) {
            case "accept":
                application.setStatus(Application.ApplicationStatus.ACCEPTED);
                break;
            case "reject":
                application.setStatus(Application.ApplicationStatus.REJECTED);
                break;
            case "request_info":
                application.setStatus(Application.ApplicationStatus.REQUEST_INFO);
                break;
            default:
                return ResponseEntity.badRequest().build();
        }
        
        // Add note if provided
        if (request.getNote() != null && !request.getNote().trim().isEmpty()) {
            String existingNotes = application.getNotes() != null ? application.getNotes() : "";
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            String newNote = String.format("[%s - %s] %s: %s\n", 
                    timestamp, agentId, request.getAction(), request.getNote());
            application.setNotes(existingNotes + newNote);
        }
        
        applicationRepository.save(application);
        
        // Create audit log
        createAuditLog(agentId, request.getAction().toUpperCase(), "APPLICATION", id,
                Map.of("previousStatus", previousStatus, 
                       "newStatus", application.getStatus().toString(),
                       "note", request.getNote() != null ? request.getNote() : ""));
        
        return ResponseEntity.ok(convertToDto(application));
    }
    
    /**
     * Export application data as CSV
     */
    @GetMapping("/applications/{id}/export")
    public void exportApplicationCsv(
            @PathVariable String id,
            HttpServletResponse response) throws IOException {
        
        log.info("Exporting application {} as CSV", id);
        
        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Application not found: " + id));
        
        // Set response headers
        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", 
                "attachment; filename=\"application_" + id + "_" + 
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".csv\"");
        
        // Write CSV
        PrintWriter writer = response.getWriter();
        
        // Write headers
        writer.println("Field,Value");
        
        // Write data
        writer.println("Application ID," + escapeCSV(application.getId()));
        writer.println("Applicant Name," + escapeCSV(application.getApplicantName()));
        writer.println("Email," + escapeCSV(application.getEmail()));
        writer.println("Phone," + escapeCSV(application.getPhone()));
        writer.println("Status," + application.getStatus());
        writer.println("Priority Score," + application.getPriorityScore());
        writer.println("Is Urgent," + application.getIsUrgent());
        writer.println("Fields Completed," + application.getFieldsCompleted() + "/" + application.getTotalFields());
        writer.println("Assigned Agent," + escapeCSV(application.getAssignedAgent()));
        writer.println("Created At," + application.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        writer.println("Updated At," + application.getUpdatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        writer.println("Notes," + escapeCSV(application.getNotes()));
        
        // Add audit log
        writer.println("\nAudit Log");
        writer.println("Timestamp,Actor,Action,Data");
        
        List<AuditLog> auditLogs = auditLogRepository.findByTargetTypeAndTargetIdOrderByTimestampDesc("APPLICATION", id);
        for (AuditLog log : auditLogs) {
            writer.println(log.getTimestamp().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + "," +
                          escapeCSV(log.getActorId()) + "," +
                          escapeCSV(log.getAction()) + "," +
                          escapeCSV(log.getData()));
        }
        
        writer.flush();
        writer.close();
        
        // Create audit log
        createAuditLog("system", "EXPORT", "APPLICATION", id, Map.of());
    }
    
    /**
     * Get audit logs for an application
     */
    @GetMapping("/applications/{id}/audit")
    public ResponseEntity<List<AuditLog>> getAuditLogs(@PathVariable String id) {
        List<AuditLog> logs = auditLogRepository.findByTargetTypeAndTargetIdOrderByTimestampDesc("APPLICATION", id);
        return ResponseEntity.ok(logs);
    }
    
    private ApplicationDto convertToDto(Application application) {
        return ApplicationDto.builder()
                .id(application.getId())
                .applicantName(application.getApplicantName())
                .email(application.getEmail())
                .phone(application.getPhone())
                .status(application.getStatus().toString())
                .assignedAgent(application.getAssignedAgent())
                .priorityScore(application.getPriorityScore())
                .isUrgent(application.getIsUrgent())
                .fieldsCompleted(application.getFieldsCompleted())
                .totalFields(application.getTotalFields())
                .createdAt(application.getCreatedAt())
                .updatedAt(application.getUpdatedAt())
                .notes(application.getNotes())
                .build();
    }
    
    private void createAuditLog(String actorId, String action, String targetType, String targetId, Map<String, Object> data) {
        try {
            AuditLog log = AuditLog.builder()
                    .actorId(actorId)
                    .action(action)
                    .targetType(targetType)
                    .targetId(targetId)
                    .data(objectMapper.writeValueAsString(data))
                    .timestamp(LocalDateTime.now())
                    .build();
            auditLogRepository.save(log);
        } catch (Exception e) {
            log.error("Failed to create audit log", e);
        }
    }
    
    private String escapeCSV(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
