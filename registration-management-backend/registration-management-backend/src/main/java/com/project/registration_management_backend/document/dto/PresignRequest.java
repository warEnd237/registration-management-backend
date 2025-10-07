package com.project.registration_management_backend.document.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PresignRequest {
    private String applicationId;
    private String docType;
    private String fileName;
    private String contentType;
    private Long size;
}
