package com.project.registration_management_backend.ocr.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OcrJobMessage implements Serializable {
    private String documentId;
    private String s3Key;
    private Integer attempt;
    private Long timestamp;
}
