package com.project.registration_management_backend.document.service;

import com.project.registration_management_backend.config.RabbitMQConfig;
import com.project.registration_management_backend.document.dto.CompleteUploadRequest;
import com.project.registration_management_backend.document.dto.PresignRequest;
import com.project.registration_management_backend.document.dto.PresignResponse;
import com.project.registration_management_backend.document.entity.Document;
import com.project.registration_management_backend.document.repository.DocumentRepository;
import com.project.registration_management_backend.ocr.dto.OcrJobMessage;
import io.minio.*;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {
    
    private final DocumentRepository documentRepository;
    private final MinioClient minioClient;
    private final RabbitTemplate rabbitTemplate;
    
    @Value("${minio.bucket-name:registration-documents}")
    private String bucketName;
    
    @Value("${minio.presign-expiry-minutes:60}")
    private int presignExpiryMinutes;
    
    @Transactional
    public PresignResponse generatePresignedUrl(PresignRequest request) {
        try {
            // Create bucket if it doesn't exist
            ensureBucketExists();
            
            // Generate unique S3 key
            String s3Key = generateS3Key(request.getApplicationId(), request.getDocType(), request.getFileName());
            
            // Create document record with UPLOADING status
            Document document = Document.builder()
                    .applicationId(request.getApplicationId())
                    .docType(request.getDocType())
                    .fileName(request.getFileName())
                    .s3Key(s3Key)
                    .contentType(request.getContentType())
                    .size(request.getSize())
                    .status(Document.DocumentStatus.UPLOADING)
                    .build();
            
            document = documentRepository.save(document);
            
            // Generate presigned URL for PUT
            String presignedUrl = minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.PUT)
                            .bucket(bucketName)
                            .object(s3Key)
                            .expiry(presignExpiryMinutes, TimeUnit.MINUTES)
                            .build()
            );
            
            return PresignResponse.builder()
                    .url(presignedUrl)
                    .fields(new HashMap<>()) // MinIO doesn't require additional fields
                    .expiresAt(LocalDateTime.now().plusMinutes(presignExpiryMinutes))
                    .documentId(document.getId())
                    .build();
                    
        } catch (Exception e) {
            log.error("Error generating presigned URL: ", e);
            throw new RuntimeException("Failed to generate presigned URL", e);
        }
    }
    
    @Transactional
    public Document completeUpload(CompleteUploadRequest request) {
        try {
            // Find document
            Document document = documentRepository.findById(request.getDocumentId())
                    .orElseThrow(() -> new RuntimeException("Document not found"));
            
            // Verify object exists in MinIO
            StatObjectResponse stat = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(bucketName)
                            .object(document.getS3Key())
                            .build()
            );
            
            // Verify size and content type
            document.setSize(stat.size());
            document.setContentType(stat.contentType());
            
            // Verify checksum if provided
            if (request.getChecksum() != null) {
                String actualChecksum = calculateChecksum(document.getS3Key());
                if (!request.getChecksum().equalsIgnoreCase(actualChecksum)) {
                    document.setStatus(Document.DocumentStatus.REJECTED);
                    document.setScanResult("CHECKSUM_MISMATCH");
                    documentRepository.save(document);
                    throw new RuntimeException("Checksum mismatch");
                }
                document.setChecksum(request.getChecksum());
            }
            
            // Stub ClamAV scan (always returns CLEAN since ClamAV might not be installed)
            String scanResult = performVirusScan(document.getS3Key());
            document.setScanResult(scanResult);
            
            // Update status based on scan result
            if ("CLEAN".equals(scanResult)) {
                document.setStatus(Document.DocumentStatus.READY);
                Document savedDocument = documentRepository.save(document);
                
                // Enqueue OCR job
                publishOcrJob(savedDocument);
                
                return savedDocument;
            } else {
                document.setStatus(Document.DocumentStatus.REJECTED);
                return documentRepository.save(document);
            }
            
        } catch (Exception e) {
            log.error("Error completing upload: ", e);
            // Mark document as failed
            Document document = documentRepository.findById(request.getDocumentId()).orElse(null);
            if (document != null) {
                document.setStatus(Document.DocumentStatus.FAILED);
                documentRepository.save(document);
            }
            throw new RuntimeException("Failed to complete upload", e);
        }
    }
    
    public String generatePreviewUrl(String documentId) {
        try {
            Document document = documentRepository.findById(documentId)
                    .orElseThrow(() -> new RuntimeException("Document not found"));
            
            // Generate presigned URL for GET
            return minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.GET)
                            .bucket(bucketName)
                            .object(document.getS3Key())
                            .expiry(15, TimeUnit.MINUTES) // Short-lived preview URL
                            .build()
            );
            
        } catch (Exception e) {
            log.error("Error generating preview URL: ", e);
            throw new RuntimeException("Failed to generate preview URL", e);
        }
    }
    
    private void ensureBucketExists() throws Exception {
        boolean exists = minioClient.bucketExists(
                BucketExistsArgs.builder()
                        .bucket(bucketName)
                        .build()
        );
        
        if (!exists) {
            minioClient.makeBucket(
                    MakeBucketArgs.builder()
                            .bucket(bucketName)
                            .build()
            );
            log.info("Created bucket: {}", bucketName);
        }
    }
    
    private String generateS3Key(String applicationId, String docType, String fileName) {
        String uuid = UUID.randomUUID().toString();
        String extension = fileName.substring(fileName.lastIndexOf('.'));
        return String.format("%s/%s/%s%s", applicationId, docType, uuid, extension);
    }
    
    private String calculateChecksum(String s3Key) {
        try (InputStream stream = minioClient.getObject(
                GetObjectArgs.builder()
                        .bucket(bucketName)
                        .object(s3Key)
                        .build()
        )) {
            return DigestUtils.sha256Hex(stream);
        } catch (Exception e) {
            log.error("Error calculating checksum: ", e);
            throw new RuntimeException("Failed to calculate checksum", e);
        }
    }
    
    /**
     * Stub for ClamAV virus scan
     * In production, this should integrate with actual ClamAV service
     */
    private String performVirusScan(String s3Key) {
        // TODO: Integrate with ClamAV when available
        // For now, always return CLEAN
        log.info("Performing virus scan on: {} (STUBBED - returning CLEAN)", s3Key);
        return "CLEAN";
    }
    
    private void publishOcrJob(Document document) {
        try {
            OcrJobMessage message = OcrJobMessage.builder()
                    .documentId(document.getId())
                    .s3Key(document.getS3Key())
                    .attempt(1)
                    .timestamp(System.currentTimeMillis())
                    .build();
            
            rabbitTemplate.convertAndSend(RabbitMQConfig.OCR_QUEUE, message);
            log.info("Published OCR job for document: {}", document.getId());
            
            // Update document status to OCR_PROCESSING
            document.setStatus(Document.DocumentStatus.OCR_PROCESSING);
            documentRepository.save(document);
            
        } catch (Exception e) {
            log.error("Failed to publish OCR job for document: {}", document.getId(), e);
        }
    }
}
