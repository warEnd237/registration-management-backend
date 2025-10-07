package com.project.registration_management_backend.email.service;

import com.project.registration_management_backend.email.model.EmailTemplate;
import com.project.registration_management_backend.email.model.EmailRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final RestTemplate restTemplate = new RestTemplate();
    
    @Value("${spring.mail.username}")
    private String fromEmail;
    
    @Value("${mjml.api.url:https://api.mjml.io/v1/render}")
    private String mjmlApiUrl;
    
    @Value("${mjml.api.key:}")
    private String mjmlApiKey;
    
    @Value("${mjml.api.secret:}")
    private String mjmlApiSecret;

    /**
     * Send email with MJML template
     */
    public CompletableFuture<Boolean> sendEmail(EmailRequest emailRequest) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Get appropriate template
                String mjmlTemplate = getMjmlTemplate(emailRequest.getTemplateType());
                
                // Process template with variables
                String processedMjml = processTemplate(mjmlTemplate, emailRequest.getVariables());
                
                // Convert MJML to HTML
                String htmlContent = convertMjmlToHtml(processedMjml);
                
                // Send email
                sendHtmlEmail(
                    emailRequest.getTo(),
                    emailRequest.getSubject(),
                    htmlContent,
                    emailRequest.getCc(),
                    emailRequest.getBcc()
                );
                
                log.info("Email sent successfully to {}", emailRequest.getTo());
                return true;
            } catch (Exception e) {
                log.error("Failed to send email to {}: {}", emailRequest.getTo(), e.getMessage());
                return false;
            }
        });
    }

    /**
     * Send verification code email
     */
    public void sendVerificationCode(String to, String code) {
        Map<String, Object> variables = Map.of(
            "code", code,
            "validityMinutes", "10",
            "timestamp", LocalDateTime.now().toString()
        );
        
        EmailRequest request = EmailRequest.builder()
            .to(to)
            .subject("Email Verification Code")
            .templateType(EmailTemplate.VERIFICATION_CODE)
            .variables(variables)
            .build();
            
        sendEmail(request);
    }

    /**
     * Send application confirmation email
     */
    public void sendApplicationConfirmation(String to, String applicationId, Map<String, Object> details) {
        Map<String, Object> variables = Map.of(
            "applicationId", applicationId,
            "applicantName", details.get("name"),
            "submittedDate", LocalDateTime.now().toString(),
            "trackingUrl", "https://enrollment.edu/track/" + applicationId
        );
        
        EmailRequest request = EmailRequest.builder()
            .to(to)
            .subject("Application Received - " + applicationId)
            .templateType(EmailTemplate.APPLICATION_CONFIRMATION)
            .variables(variables)
            .build();
            
        sendEmail(request);
    }

    /**
     * Send status update email
     */
    public void sendStatusUpdate(String to, String applicationId, String status, String message) {
        Map<String, Object> variables = Map.of(
            "applicationId", applicationId,
            "status", status,
            "message", message,
            "updateTime", LocalDateTime.now().toString()
        );
        
        EmailRequest request = EmailRequest.builder()
            .to(to)
            .subject("Application Status Update - " + applicationId)
            .templateType(EmailTemplate.STATUS_UPDATE)
            .variables(variables)
            .build();
            
        sendEmail(request);
    }

    /**
     * Get MJML template based on type
     */
    private String getMjmlTemplate(EmailTemplate templateType) {
        switch (templateType) {
            case VERIFICATION_CODE:
                return getVerificationCodeTemplate();
            case APPLICATION_CONFIRMATION:
                return getApplicationConfirmationTemplate();
            case STATUS_UPDATE:
                return getStatusUpdateTemplate();
            case DOCUMENT_REQUEST:
                return getDocumentRequestTemplate();
            case APPEAL_CONFIRMATION:
                return getAppealConfirmationTemplate();
            default:
                return getDefaultTemplate();
        }
    }

    private String getVerificationCodeTemplate() {
        return """
            <mjml>
              <mj-head>
                <mj-title>Email Verification</mj-title>
                <mj-attributes>
                  <mj-all font-family="Arial, sans-serif"/>
                  <mj-text font-size="14px" line-height="1.6" color="#333333"/>
                </mj-attributes>
              </mj-head>
              <mj-body background-color="#f4f4f4">
                <mj-section background-color="#2196F3" padding="20px">
                  <mj-column>
                    <mj-text color="#ffffff" font-size="24px" align="center" font-weight="bold">
                      Email Verification
                    </mj-text>
                  </mj-column>
                </mj-section>
                <mj-section background-color="#ffffff" padding="30px">
                  <mj-column>
                    <mj-text font-size="16px">
                      Your verification code is:
                    </mj-text>
                    <mj-text font-size="32px" font-weight="bold" align="center" color="#2196F3" padding="20px">
                      [[${code}]]
                    </mj-text>
                    <mj-text>
                      This code will expire in [[${validityMinutes}]] minutes.
                    </mj-text>
                    <mj-text>
                      If you didn't request this code, please ignore this email.
                    </mj-text>
                  </mj-column>
                </mj-section>
                <mj-section padding="20px">
                  <mj-column>
                    <mj-text align="center" font-size="12px" color="#666666">
                      © 2025 Online Registration Platform. All rights reserved.
                    </mj-text>
                  </mj-column>
                </mj-section>
              </mj-body>
            </mjml>
        """;
    }

    private String getApplicationConfirmationTemplate() {
        return """
            <mjml>
              <mj-head>
                <mj-title>Application Confirmation</mj-title>
                <mj-attributes>
                  <mj-all font-family="Arial, sans-serif"/>
                  <mj-text font-size="14px" line-height="1.6" color="#333333"/>
                </mj-attributes>
              </mj-head>
              <mj-body background-color="#f4f4f4">
                <mj-section background-color="#4CAF50" padding="20px">
                  <mj-column>
                    <mj-text color="#ffffff" font-size="24px" align="center" font-weight="bold">
                      Application Received!
                    </mj-text>
                  </mj-column>
                </mj-section>
                <mj-section background-color="#ffffff" padding="30px">
                  <mj-column>
                    <mj-text font-size="18px" font-weight="bold">
                      Dear [[${applicantName}]],
                    </mj-text>
                    <mj-text>
                      We have successfully received your application.
                    </mj-text>
                    <mj-divider border-color="#E0E0E0" padding="20px 0"/>
                    <mj-text>
                      <strong>Application ID:</strong> [[${applicationId}]]<br/>
                      <strong>Submitted Date:</strong> [[${submittedDate}]]
                    </mj-text>
                    <mj-text>
                      Your application is now being reviewed. You can expect to hear from us within 24-48 hours.
                    </mj-text>
                    <mj-button background-color="#2196F3" href="[[${trackingUrl}]]">
                      Track Application
                    </mj-button>
                    <mj-text font-size="12px" color="#666666">
                      <strong>Next Steps:</strong><br/>
                      1. Your application will undergo pre-validation (approx. 2 minutes)<br/>
                      2. Manual review by our admissions team (24-48 hours)<br/>
                      3. You will receive a status update via email
                    </mj-text>
                  </mj-column>
                </mj-section>
                <mj-section padding="20px">
                  <mj-column>
                    <mj-text align="center" font-size="12px" color="#666666">
                      © 2025 Online Registration Platform. All rights reserved.
                    </mj-text>
                  </mj-column>
                </mj-section>
              </mj-body>
            </mjml>
        """;
    }

    private String getStatusUpdateTemplate() {
        return """
            <mjml>
              <mj-head>
                <mj-title>Application Status Update</mj-title>
              </mj-head>
              <mj-body background-color="#f4f4f4">
                <mj-section background-color="#FF9800" padding="20px">
                  <mj-column>
                    <mj-text color="#ffffff" font-size="24px" align="center" font-weight="bold">
                      Status Update
                    </mj-text>
                  </mj-column>
                </mj-section>
                <mj-section background-color="#ffffff" padding="30px">
                  <mj-column>
                    <mj-text font-size="16px">
                      <strong>Application ID:</strong> [[${applicationId}]]
                    </mj-text>
                    <mj-text font-size="18px" font-weight="bold" color="#FF9800">
                      Status: [[${status}]]
                    </mj-text>
                    <mj-text>
                      [[${message}]]
                    </mj-text>
                    <mj-text font-size="12px" color="#666666">
                      Updated: [[${updateTime}]]
                    </mj-text>
                  </mj-column>
                </mj-section>
              </mj-body>
            </mjml>
        """;
    }

    private String getDocumentRequestTemplate() {
        return """
            <mjml>
              <mj-head>
                <mj-title>Additional Documents Required</mj-title>
              </mj-head>
              <mj-body background-color="#f4f4f4">
                <mj-section background-color="#f44336" padding="20px">
                  <mj-column>
                    <mj-text color="#ffffff" font-size="24px" align="center" font-weight="bold">
                      Documents Required
                    </mj-text>
                  </mj-column>
                </mj-section>
                <mj-section background-color="#ffffff" padding="30px">
                  <mj-column>
                    <mj-text>
                      We need additional documents to process your application.
                    </mj-text>
                    <mj-text>
                      Please upload the requested documents within 48 hours.
                    </mj-text>
                  </mj-column>
                </mj-section>
              </mj-body>
            </mjml>
        """;
    }

    private String getAppealConfirmationTemplate() {
        return """
            <mjml>
              <mj-head>
                <mj-title>Appeal Received</mj-title>
              </mj-head>
              <mj-body background-color="#f4f4f4">
                <mj-section background-color="#9C27B0" padding="20px">
                  <mj-column>
                    <mj-text color="#ffffff" font-size="24px" align="center" font-weight="bold">
                      Appeal Received
                    </mj-text>
                  </mj-column>
                </mj-section>
                <mj-section background-color="#ffffff" padding="30px">
                  <mj-column>
                    <mj-text>
                      Your appeal has been received and will be reviewed.
                    </mj-text>
                  </mj-column>
                </mj-section>
              </mj-body>
            </mjml>
        """;
    }

    private String getDefaultTemplate() {
        return """
            <mjml>
              <mj-head>
                <mj-title>Notification</mj-title>
              </mj-head>
              <mj-body>
                <mj-section>
                  <mj-column>
                    <mj-text>[[${content}]]</mj-text>
                  </mj-column>
                </mj-section>
              </mj-body>
            </mjml>
        """;
    }

    /**
     * Process template with Thymeleaf
     */
    private String processTemplate(String template, Map<String, Object> variables) {
        Context context = new Context();
        context.setVariables(variables);
        return templateEngine.process(template, context);
    }

    /**
     * Convert MJML to HTML using MJML API or fallback
     */
    private String convertMjmlToHtml(String mjml) {
        if (mjmlApiKey.isEmpty() || mjmlApiSecret.isEmpty()) {
            // Fallback: Return basic HTML if MJML API not configured
            return convertToBasicHtml(mjml);
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBasicAuth(mjmlApiKey, mjmlApiSecret);

            Map<String, String> requestBody = Map.of("mjml", mjml);
            HttpEntity<Map<String, String>> request = new HttpEntity<>(requestBody, headers);

            ResponseEntity<Map> response = restTemplate.exchange(
                mjmlApiUrl,
                HttpMethod.POST,
                request,
                Map.class
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                @SuppressWarnings("unchecked")
                Map<String, Object> body = (Map<String, Object>) response.getBody();
                if (body != null) {
                    return (String) body.get("html");
                }
            }
        } catch (Exception e) {
            log.error("Failed to convert MJML to HTML: {}", e.getMessage());
        }

        return convertToBasicHtml(mjml);
    }

    /**
     * Basic MJML to HTML converter (fallback)
     */
    private String convertToBasicHtml(String mjml) {
        // Extract content from MJML and create basic HTML
        String content = mjml.replaceAll("<[^>]+>", "");
        return String.format("""
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>
                    body { font-family: Arial, sans-serif; margin: 0; padding: 20px; background-color: #f4f4f4; }
                    .container { max-width: 600px; margin: 0 auto; background-color: white; padding: 20px; border-radius: 8px; }
                </style>
            </head>
            <body>
                <div class="container">%s</div>
            </body>
            </html>
            """, content);
    }

    /**
     * Send HTML email
     */
    private void sendHtmlEmail(String to, String subject, String htmlContent, String cc, String bcc) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.toString());
        
        helper.setFrom(fromEmail);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlContent, true);
        
        if (cc != null && !cc.isEmpty()) {
            helper.setCc(cc);
        }
        
        if (bcc != null && !bcc.isEmpty()) {
            helper.setBcc(bcc);
        }
        
        mailSender.send(message);
    }
}
