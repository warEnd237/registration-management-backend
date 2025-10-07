package com.project.registration_management_backend.document.repository;

import com.project.registration_management_backend.document.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentRepository extends JpaRepository<Document, String> {
    
    List<Document> findByApplicationId(String applicationId);
    
    Optional<Document> findByS3Key(String s3Key);
    
    List<Document> findByApplicationIdAndStatus(String applicationId, Document.DocumentStatus status);
}
