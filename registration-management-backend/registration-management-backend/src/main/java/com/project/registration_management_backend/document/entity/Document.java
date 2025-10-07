package com.project.registration_management_backend.document.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "documents")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Document {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    
    @Column(name = "application_id", nullable = false)
    private String applicationId;
    
    @Column(name = "doc_type", nullable = false)
    private String docType;
    
    @Column(name = "file_name", nullable = false)
    private String fileName;
    
    @Column(name = "s3_key", nullable = false, unique = true)
    private String s3Key;
    
    @Column(name = "content_type")
    private String contentType;
    
    @Column(name = "size")
    private Long size;
    
    @Column(name = "checksum")
    private String checksum;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private DocumentStatus status;
    
    @Column(name = "scan_result")
    private String scanResult;
    
    @Column(name = "ocr_text", columnDefinition = "TEXT")
    private String ocrText;
    
    @Column(name = "ocr_confidence")
    private Float ocrConfidence;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    public enum DocumentStatus {
        UPLOADING,
        READY,
        REJECTED,
        FAILED,
        OCR_PROCESSING,
        OCR_DONE,
        OCR_MANUAL_REVIEW
    }
}
