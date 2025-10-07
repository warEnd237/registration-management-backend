package com.project.registration_management_backend.ocr.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OcrExtractedData {
    private String fullText;
    private String name;
    private String dateOfBirth;
    private String documentNumber;
    private Float nameConfidence;
    private Float dobConfidence;
    private Float docNumberConfidence;
    private Float overallConfidence;
}
