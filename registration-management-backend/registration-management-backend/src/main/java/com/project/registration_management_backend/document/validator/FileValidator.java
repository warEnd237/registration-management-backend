package com.project.registration_management_backend.document.validator;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Component
@Slf4j
public class FileValidator {

    @Value("${file.max-size:5242880}") // 5MB default
    private long maxFileSize;
    
    @Value("${file.allowed-extensions:pdf,jpg,jpeg,png}")
    private String allowedExtensions;
    
    @Value("${file.allowed-mime-types:application/pdf,image/jpeg,image/png}")
    private String allowedMimeTypes;

    private static final Set<String> EXECUTABLE_EXTENSIONS = new HashSet<>(Arrays.asList(
        "exe", "bat", "cmd", "com", "pif", "scr", "vbs", "js", "jar", "msi", "app", "deb", "rpm"
    ));

    private static final byte[] PDF_MAGIC = {0x25, 0x50, 0x44, 0x46}; // %PDF
    private static final byte[] JPG_MAGIC = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MAGIC = {(byte) 0x89, 0x50, 0x4E, 0x47};

    /**
     * Validate file upload
     */
    public ValidationResult validateFile(MultipartFile file, DocumentType documentType) {
        ValidationResult result = new ValidationResult();
        
        // Check if file is empty
        if (file.isEmpty()) {
            result.addError("File is empty");
            return result;
        }
        
        // Check file size
        if (!validateFileSize(file, documentType)) {
            long maxSizeMB = getMaxSizeForType(documentType) / (1024 * 1024);
            result.addError(String.format("File size exceeds maximum limit of %dMB", maxSizeMB));
        }
        
        // Check file extension
        String fileName = file.getOriginalFilename();
        if (fileName == null || !validateFileExtension(fileName, documentType)) {
            result.addError("Invalid file type. Allowed types: " + getAllowedExtensionsForType(documentType));
        }
        
        // Check MIME type
        if (!validateMimeType(file.getContentType(), documentType)) {
            result.addError("Invalid file content type");
        }
        
        // Check for malicious content
        if (isExecutableFile(fileName)) {
            result.addError("Executable files are not allowed");
        }
        
        // Validate magic bytes (file signature)
        try {
            if (!validateMagicBytes(file, documentType)) {
                result.addError("File content does not match the expected format");
            }
        } catch (IOException e) {
            log.error("Error reading file for validation: {}", e.getMessage());
            result.addError("Error validating file content");
        }
        
        return result;
    }

    /**
     * Validate file size based on document type
     */
    private boolean validateFileSize(MultipartFile file, DocumentType documentType) {
        long maxSize = getMaxSizeForType(documentType);
        return file.getSize() <= maxSize;
    }

    /**
     * Get max file size for document type
     */
    private long getMaxSizeForType(DocumentType documentType) {
        switch (documentType) {
            case PASSPORT_PHOTO:
                return 2 * 1024 * 1024; // 2MB for photos
            case DIPLOMA:
            case ID_CARD:
            case BIRTH_CERTIFICATE:
            case MEDICAL_CERTIFICATE:
                return 5 * 1024 * 1024; // 5MB for documents
            case TRANSCRIPT:
            case RECOMMENDATION_LETTER:
                return 10 * 1024 * 1024; // 10MB for larger documents
            default:
                return maxFileSize;
        }
    }

    /**
     * Validate file extension
     */
    private boolean validateFileExtension(String fileName, DocumentType documentType) {
        if (fileName == null || !fileName.contains(".")) {
            return false;
        }
        
        String extension = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
        Set<String> allowedExts = getAllowedExtensionsForType(documentType);
        
        return allowedExts.contains(extension);
    }

    /**
     * Get allowed extensions for document type
     */
    private Set<String> getAllowedExtensionsForType(DocumentType documentType) {
        switch (documentType) {
            case PASSPORT_PHOTO:
                return new HashSet<>(Arrays.asList("jpg", "jpeg", "png"));
            case DIPLOMA:
            case TRANSCRIPT:
            case BIRTH_CERTIFICATE:
            case MEDICAL_CERTIFICATE:
            case RECOMMENDATION_LETTER:
                return new HashSet<>(Arrays.asList("pdf", "jpg", "jpeg", "png"));
            case ID_CARD:
                return new HashSet<>(Arrays.asList("jpg", "jpeg", "png", "pdf"));
            default:
                return new HashSet<>(Arrays.asList(allowedExtensions.split(",")));
        }
    }

    /**
     * Validate MIME type
     */
    private boolean validateMimeType(String mimeType, DocumentType documentType) {
        if (mimeType == null) {
            return false;
        }
        
        Set<String> allowedTypes = getAllowedMimeTypesForType(documentType);
        return allowedTypes.contains(mimeType.toLowerCase());
    }

    /**
     * Get allowed MIME types for document type
     */
    private Set<String> getAllowedMimeTypesForType(DocumentType documentType) {
        switch (documentType) {
            case PASSPORT_PHOTO:
                return new HashSet<>(Arrays.asList("image/jpeg", "image/png"));
            case DIPLOMA:
            case TRANSCRIPT:
            case BIRTH_CERTIFICATE:
            case MEDICAL_CERTIFICATE:
            case RECOMMENDATION_LETTER:
                return new HashSet<>(Arrays.asList("application/pdf", "image/jpeg", "image/png"));
            case ID_CARD:
                return new HashSet<>(Arrays.asList("image/jpeg", "image/png", "application/pdf"));
            default:
                return new HashSet<>(Arrays.asList(allowedMimeTypes.split(",")));
        }
    }

    /**
     * Check if file is executable
     */
    private boolean isExecutableFile(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return false;
        }
        
        String extension = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
        return EXECUTABLE_EXTENSIONS.contains(extension);
    }

    /**
     * Validate file magic bytes (file signature)
     */
    private boolean validateMagicBytes(MultipartFile file, DocumentType documentType) throws IOException {
        byte[] fileBytes = file.getBytes();
        
        if (fileBytes.length < 4) {
            return false;
        }
        
        // Check PDF magic bytes
        if (startsWith(fileBytes, PDF_MAGIC)) {
            return isAllowedForType("pdf", documentType);
        }
        
        // Check JPEG magic bytes
        if (startsWith(fileBytes, JPG_MAGIC)) {
            return isAllowedForType("jpg", documentType);
        }
        
        // Check PNG magic bytes
        if (startsWith(fileBytes, PNG_MAGIC)) {
            return isAllowedForType("png", documentType);
        }
        
        // Unknown file type
        return false;
    }

    /**
     * Check if byte array starts with magic bytes
     */
    private boolean startsWith(byte[] array, byte[] prefix) {
        if (array.length < prefix.length) {
            return false;
        }
        
        for (int i = 0; i < prefix.length; i++) {
            if (array[i] != prefix[i]) {
                return false;
            }
        }
        
        return true;
    }

    /**
     * Check if file type is allowed for document type
     */
    private boolean isAllowedForType(String fileType, DocumentType documentType) {
        Set<String> allowed = getAllowedExtensionsForType(documentType);
        return allowed.contains(fileType) || allowed.contains(fileType + "eg"); // Handle jpg/jpeg
    }

    /**
     * Document type enum
     */
    public enum DocumentType {
        DIPLOMA,
        ID_CARD,
        BIRTH_CERTIFICATE,
        PASSPORT_PHOTO,
        MEDICAL_CERTIFICATE,
        RECOMMENDATION_LETTER,
        TRANSCRIPT,
        OTHER
    }

    /**
     * Validation result class
     */
    public static class ValidationResult {
        private boolean valid = true;
        private Set<String> errors = new HashSet<>();
        
        public void addError(String error) {
            this.valid = false;
            this.errors.add(error);
        }
        
        public boolean isValid() {
            return valid;
        }
        
        public Set<String> getErrors() {
            return errors;
        }
        
        public String getErrorMessage() {
            return String.join("; ", errors);
        }
    }
}
