package com.project.registration_management_backend.application.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.Map;

@Data
public class ApplicationRequest {
    
    // Personal Information
    @NotBlank(message = "Full name is required")
    @Size(max = 100, message = "Full name must not exceed 100 characters")
    private String fullName;
    
    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email address")
    private String email;
    
    @NotBlank(message = "Phone number is required")
    @Size(max = 20, message = "Phone number must not exceed 20 characters")
    private String phone;
    
    @NotNull(message = "Date of birth is required")
    private LocalDate dateOfBirth;
    
    @NotBlank(message = "Address is required")
    @Size(max = 200, message = "Address must not exceed 200 characters")
    private String address;
    
    @NotBlank(message = "City is required")
    @Size(max = 50, message = "City must not exceed 50 characters")
    private String city;
    
    @NotBlank(message = "Country is required")
    @Size(max = 50, message = "Country must not exceed 50 characters")
    private String country;
    
    @Size(max = 10, message = "Postal code must not exceed 10 characters")
    private String postalCode;
    
    // Academic Background
    @NotBlank(message = "Education level is required")
    private String educationLevel;
    
    @NotBlank(message = "Institution name is required")
    @Size(max = 100, message = "Institution name must not exceed 100 characters")
    private String institution;
    
    @NotBlank(message = "Field of study is required")
    @Size(max = 100, message = "Field of study must not exceed 100 characters")
    private String fieldOfStudy;
    
    @NotNull(message = "Graduation year is required")
    private Integer graduationYear;
    
    private Double gpa;
    
    // Program Information
    @NotBlank(message = "Program type is required")
    private String programType;
    
    @NotBlank(message = "Specialization is required")
    @Size(max = 100, message = "Specialization must not exceed 100 characters")
    private String specialization;
    
    private LocalDate preferredStartDate;
    
    // Additional Information
    @Size(max = 1000, message = "Personal statement must not exceed 1000 characters")
    private String personalStatement;
    
    @Size(max = 500, message = "Work experience must not exceed 500 characters")
    private String workExperience;
    
    private Boolean hasScholarship;
    
    private Boolean isUrgent = false;
    
    // Document References (will be uploaded separately)
    private String transcriptDocumentId;
    private String cvDocumentId;
    private String motivationLetterDocumentId;
    private String recommendationLetterDocumentId;
    
    // Additional metadata
    private Map<String, Object> additionalData;
}
