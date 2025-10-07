package com.project.registration_management_backend.email.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailRequest {
    private String to;
    private String cc;
    private String bcc;
    private String subject;
    private EmailTemplate templateType;
    private Map<String, Object> variables;
    private boolean scheduled;
    private String scheduledTime;
    private int priority; // 1 = high, 2 = normal, 3 = low
}
