package com.project.registration_management_backend.workflow.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "applications")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Application {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    
    @Column(name = "applicant_name", nullable = false)
    private String applicantName;
    
    @Column(name = "email")
    private String email;
    
    @Column(name = "phone")
    private String phone;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ApplicationStatus status;
    
    @Column(name = "assigned_agent")
    private String assignedAgent;
    
    @Column(name = "priority_score")
    private Float priorityScore;
    
    @Column(name = "is_urgent")
    private Boolean isUrgent;
    
    @Column(name = "fields_completed")
    private Integer fieldsCompleted;
    
    @Column(name = "total_fields")
    private Integer totalFields;
    
    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;
    
    @Column(name = "application_data", columnDefinition = "TEXT")
    private String applicationData;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) {
            status = ApplicationStatus.PENDING;
        }
        if (isUrgent == null) {
            isUrgent = false;
        }
        if (totalFields == null) {
            totalFields = 10; // Default required fields
        }
        if (fieldsCompleted == null) {
            fieldsCompleted = 0;
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    public enum ApplicationStatus {
        PENDING,
        IN_REVIEW,
        ACCEPTED,
        REJECTED,
        REQUEST_INFO
    }
}
