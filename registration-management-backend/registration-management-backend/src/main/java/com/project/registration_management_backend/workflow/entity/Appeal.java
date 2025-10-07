package com.project.registration_management_backend.workflow.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "appeals")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Appeal {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    
    @Column(name = "application_id", nullable = false)
    private String applicationId;
    
    @Column(name = "applicant_email", nullable = false)
    private String applicantEmail;
    
    @Column(name = "applicant_name", nullable = false)
    private String applicantName;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AppealStatus status;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "appeal_reason", nullable = false)
    private AppealReason appealReason;
    
    @Column(columnDefinition = "TEXT", nullable = false)
    private String description;
    
    @ElementCollection
    @CollectionTable(name = "appeal_documents", joinColumns = @JoinColumn(name = "appeal_id"))
    @Column(name = "document_id")
    private List<String> supportingDocuments = new ArrayList<>();
    
    @Column(name = "reviewed_by")
    private String reviewedBy;
    
    @Column(name = "review_date")
    private LocalDateTime reviewDate;
    
    @Column(name = "review_notes", columnDefinition = "TEXT")
    private String reviewNotes;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "review_decision")
    private ReviewDecision reviewDecision;
    
    @Column(name = "decision_reason", columnDefinition = "TEXT")
    private String decisionReason;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @Column(name = "deadline")
    private LocalDateTime deadline;
    
    @Column(name = "priority")
    private Integer priority;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) {
            status = AppealStatus.SUBMITTED;
        }
        if (deadline == null) {
            deadline = LocalDateTime.now().plusDays(7); // 7 days to review appeals
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    public enum AppealStatus {
        SUBMITTED,
        UNDER_REVIEW,
        ADDITIONAL_INFO_REQUIRED,
        APPROVED,
        DENIED,
        WITHDRAWN
    }
    
    public enum AppealReason {
        INCORRECT_REJECTION,
        MISSING_DOCUMENTS,
        TECHNICAL_ERROR,
        MISUNDERSTANDING,
        NEW_INFORMATION,
        OTHER
    }
    
    public enum ReviewDecision {
        APPROVE_APPEAL,
        DENY_APPEAL,
        REQUEST_MORE_INFO,
        ESCALATE
    }
}
