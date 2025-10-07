package com.project.registration_management_backend.workflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationDto {
    private String id;
    private String applicantName;
    private String email;
    private String phone;
    private String status;
    private String assignedAgent;
    private Float priorityScore;
    private Boolean isUrgent;
    private Integer fieldsCompleted;
    private Integer totalFields;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String notes;
}
