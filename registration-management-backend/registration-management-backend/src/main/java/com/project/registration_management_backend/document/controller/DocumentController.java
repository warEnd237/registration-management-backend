package com.project.registration_management_backend.document.controller;

import com.project.registration_management_backend.document.dto.CompleteUploadRequest;
import com.project.registration_management_backend.document.dto.PresignRequest;
import com.project.registration_management_backend.document.dto.PresignResponse;
import com.project.registration_management_backend.document.entity.Document;
import com.project.registration_management_backend.document.service.DocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class DocumentController {
    
    private final DocumentService documentService;
    
    @PostMapping("/presign")
    public ResponseEntity<PresignResponse> generatePresignedUrl(@RequestBody PresignRequest request) {
        log.info("Generating presigned URL for application: {}, docType: {}", 
                request.getApplicationId(), request.getDocType());
        
        // For dev, simple validation - in production, verify user owns the application
        if (request.getApplicationId() == null || request.getApplicationId().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        
        try {
            PresignResponse response = documentService.generatePresignedUrl(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error generating presigned URL", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @PostMapping("/complete")
    public ResponseEntity<Document> completeUpload(@RequestBody CompleteUploadRequest request) {
        log.info("Completing upload for document: {}", request.getDocumentId());
        
        try {
            Document document = documentService.completeUpload(request);
            return ResponseEntity.ok(document);
        } catch (Exception e) {
            log.error("Error completing upload", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @GetMapping("/{id}/preview")
    public ResponseEntity<Map<String, String>> getPreviewUrl(@PathVariable String id) {
        log.info("Generating preview URL for document: {}", id);
        
        try {
            String previewUrl = documentService.generatePreviewUrl(id);
            return ResponseEntity.ok(Map.of("url", previewUrl));
        } catch (Exception e) {
            log.error("Error generating preview URL", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
