package com.project.registration_management_backend.email.scheduler;

import com.project.registration_management_backend.email.model.EmailRequest;
import com.project.registration_management_backend.email.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailSchedulerService {

    private final Scheduler scheduler;
    private final EmailService emailService;

    /**
     * Schedule an email to be sent at a specific time
     */
    public String scheduleEmail(EmailRequest emailRequest, LocalDateTime sendTime) {
        try {
            String jobId = UUID.randomUUID().toString();
            
            JobDetail jobDetail = buildJobDetail(emailRequest, jobId);
            Trigger trigger = buildJobTrigger(jobDetail, sendTime);
            
            scheduler.scheduleJob(jobDetail, trigger);
            
            log.info("Scheduled email job {} to be sent at {}", jobId, sendTime);
            return jobId;
            
        } catch (SchedulerException e) {
            log.error("Failed to schedule email job: {}", e.getMessage());
            throw new RuntimeException("Failed to schedule email", e);
        }
    }

    /**
     * Schedule recurring emails
     */
    public String scheduleRecurringEmail(EmailRequest emailRequest, String cronExpression) {
        try {
            String jobId = UUID.randomUUID().toString();
            
            JobDetail jobDetail = buildJobDetail(emailRequest, jobId);
            Trigger trigger = buildCronTrigger(jobDetail, cronExpression);
            
            scheduler.scheduleJob(jobDetail, trigger);
            
            log.info("Scheduled recurring email job {} with cron expression: {}", jobId, cronExpression);
            return jobId;
            
        } catch (SchedulerException e) {
            log.error("Failed to schedule recurring email job: {}", e.getMessage());
            throw new RuntimeException("Failed to schedule recurring email", e);
        }
    }

    /**
     * Cancel a scheduled email job
     */
    public boolean cancelScheduledEmail(String jobId) {
        try {
            boolean deleted = scheduler.deleteJob(new JobKey(jobId, "email-jobs"));
            log.info("Email job {} cancellation status: {}", jobId, deleted);
            return deleted;
        } catch (SchedulerException e) {
            log.error("Failed to cancel email job {}: {}", jobId, e.getMessage());
            return false;
        }
    }

    /**
     * Reschedule an email job
     */
    public boolean rescheduleEmail(String jobId, LocalDateTime newTime) {
        try {
            TriggerKey triggerKey = new TriggerKey(jobId, "email-triggers");
            
            Date newDate = Date.from(newTime.atZone(ZoneId.systemDefault()).toInstant());
            
            Trigger newTrigger = TriggerBuilder.newTrigger()
                .withIdentity(triggerKey)
                .startAt(newDate)
                .build();
            
            scheduler.rescheduleJob(triggerKey, newTrigger);
            
            log.info("Rescheduled email job {} to {}", jobId, newTime);
            return true;
            
        } catch (SchedulerException e) {
            log.error("Failed to reschedule email job {}: {}", jobId, e.getMessage());
            return false;
        }
    }

    /**
     * Build job detail
     */
    private JobDetail buildJobDetail(EmailRequest emailRequest, String jobId) {
        JobDataMap jobDataMap = new JobDataMap();
        jobDataMap.put("email", emailRequest.getTo());
        jobDataMap.put("subject", emailRequest.getSubject());
        jobDataMap.put("template", emailRequest.getTemplateType().toString());
        jobDataMap.put("variables", emailRequest.getVariables());
        jobDataMap.put("cc", emailRequest.getCc());
        jobDataMap.put("bcc", emailRequest.getBcc());

        return JobBuilder.newJob(EmailJob.class)
            .withIdentity(jobId, "email-jobs")
            .withDescription("Email Job")
            .usingJobData(jobDataMap)
            .storeDurably()
            .build();
    }

    /**
     * Build trigger for one-time execution
     */
    private Trigger buildJobTrigger(JobDetail jobDetail, LocalDateTime startTime) {
        Date date = Date.from(startTime.atZone(ZoneId.systemDefault()).toInstant());
        
        return TriggerBuilder.newTrigger()
            .forJob(jobDetail)
            .withIdentity(jobDetail.getKey().getName(), "email-triggers")
            .withDescription("Email Trigger")
            .startAt(date)
            .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                .withMisfireHandlingInstructionFireNow())
            .build();
    }

    /**
     * Build cron trigger for recurring execution
     */
    private Trigger buildCronTrigger(JobDetail jobDetail, String cronExpression) {
        return TriggerBuilder.newTrigger()
            .forJob(jobDetail)
            .withIdentity(jobDetail.getKey().getName(), "email-triggers")
            .withDescription("Recurring Email Trigger")
            .withSchedule(CronScheduleBuilder.cronSchedule(cronExpression)
                .withMisfireHandlingInstructionDoNothing())
            .build();
    }
}
