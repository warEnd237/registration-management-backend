package com.project.registration_management_backend.email.scheduler;

import com.project.registration_management_backend.email.model.EmailRequest;
import com.project.registration_management_backend.email.model.EmailTemplate;
import com.project.registration_management_backend.email.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.scheduling.quartz.QuartzJobBean;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class EmailJob extends QuartzJobBean {

    private final EmailService emailService;

    @Override
    protected void executeInternal(JobExecutionContext context) throws JobExecutionException {
        log.info("Executing scheduled email job");
        
        JobDataMap jobDataMap = context.getMergedJobDataMap();
        
        String email = jobDataMap.getString("email");
        String subject = jobDataMap.getString("subject");
        String templateStr = jobDataMap.getString("template");
        Map<String, Object> variables = (Map<String, Object>) jobDataMap.get("variables");
        String cc = jobDataMap.getString("cc");
        String bcc = jobDataMap.getString("bcc");
        
        EmailRequest emailRequest = EmailRequest.builder()
            .to(email)
            .subject(subject)
            .templateType(EmailTemplate.valueOf(templateStr))
            .variables(variables)
            .cc(cc)
            .bcc(bcc)
            .build();
        
        try {
            emailService.sendEmail(emailRequest);
            log.info("Successfully sent scheduled email to {}", email);
        } catch (Exception e) {
            log.error("Failed to send scheduled email to {}: {}", email, e.getMessage());
            throw new JobExecutionException(e);
        }
    }
}
