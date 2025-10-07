package com.project.registration_management_backend.document.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "document_versions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentVersion {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    
    @Column(name = "document_id", nullable = false)
    private String documentId;
    
    @Column(name = "version_number", nullable = false)
    private Integer versionNumber;
    
    @Column(name = "s3_key", nullable = false, unique = true)
    private String s3Key;
    
    @Column(name = "checksum", nullable = false)
    private String checksum;
    
    @Column(name = "mime_type")
    private String mimeType;
    
    @Column(name = "size")
    private Long size;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Document.DocumentStatus status;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "created_by")
    private String createdBy;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
