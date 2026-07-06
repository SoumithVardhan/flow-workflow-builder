package com.flow.trigger.service;

import com.flow.auth.model.User;
import com.flow.auth.repository.UserRepository;
import com.flow.trigger.dto.CreateTriggerRequest;
import com.flow.trigger.dto.TriggerResponse;
import com.flow.trigger.job.WorkflowCronJob;
import com.flow.trigger.model.Trigger;
import com.flow.trigger.model.TriggerType;
import com.flow.trigger.repository.TriggerRepository;
import com.flow.workflow.model.Workflow;
import com.flow.workflow.repository.WorkflowRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TriggerService {

    private final TriggerRepository triggerRepository;
    private final WorkflowRepository workflowRepository;
    private final UserRepository userRepository;
    private final Scheduler scheduler;

    @Transactional
    public TriggerResponse createTrigger(String userEmail, UUID workflowId, CreateTriggerRequest request) {
        Workflow workflow = getOwnedWorkflow(userEmail, workflowId);

        if (triggerRepository.existsByWorkflowId(workflowId)) {
            throw new IllegalStateException("Workflow already has a trigger. Delete existing trigger first.");
        }

        Trigger trigger = Trigger.builder()
                .workflow(workflow)
                .type(request.getType())
                .active(false)
                .build();

        if (request.getType() == TriggerType.WEBHOOK) {
            String secret = request.getWebhookSecret() != null && !request.getWebhookSecret().isBlank()
                    ? request.getWebhookSecret()
                    : UUID.randomUUID().toString().replace("-", "");
            trigger.setWebhookSecret(secret);
        } else if (request.getType() == TriggerType.CRON) {
            if (request.getCronExpression() == null || request.getCronExpression().isBlank()) {
                throw new IllegalArgumentException("Cron expression is required for CRON triggers");
            }
            if (!org.quartz.CronExpression.isValidExpression(request.getCronExpression())) {
                throw new IllegalArgumentException("Invalid Quartz cron expression: '" + request.getCronExpression()
                        + "'. Quartz uses 6 fields (seconds included), e.g. '0 */5 * * * ?'");
            }
            trigger.setCronExpression(request.getCronExpression());
        }

        return toResponse(triggerRepository.save(trigger));
    }

    @Transactional(readOnly = true)
    public TriggerResponse getTrigger(String userEmail, UUID workflowId) {
        getOwnedWorkflow(userEmail, workflowId);
        return triggerRepository.findByWorkflowId(workflowId)
                .map(this::toResponse)
                .orElseThrow(() -> new EntityNotFoundException("No trigger configured for workflow: " + workflowId));
    }

    @Transactional
    public void deleteTrigger(String userEmail, UUID workflowId) {
        getOwnedWorkflow(userEmail, workflowId);
        Trigger trigger = triggerRepository.findByWorkflowId(workflowId)
                .orElseThrow(() -> new EntityNotFoundException("No trigger found for workflow: " + workflowId));
        deleteTrigger(trigger);
    }

    @Transactional
    public void deleteTrigger(Trigger trigger) {
        cleanupQuartzJob(trigger);
        triggerRepository.delete(trigger);
    }

    public void cleanupQuartzJob(Trigger trigger) {
        if (trigger.getType() == TriggerType.CRON && trigger.getQuartzJobKey() != null) {
            removeQuartzJob(trigger.getWorkflow().getId());
        }
    }

    public void activateTrigger(Trigger trigger) {
        if (trigger.getType() == TriggerType.CRON && trigger.getCronExpression() != null) {
            try {
                if (trigger.getQuartzJobKey() != null
                        && scheduler.checkExists(new JobKey(trigger.getQuartzJobKey(), "workflows"))) {
                    scheduler.resumeJob(new JobKey(trigger.getQuartzJobKey(), "workflows"));
                } else {
                    scheduleQuartzJob(trigger);
                }
                trigger.setActive(true);
                triggerRepository.save(trigger);
            } catch (Exception e) {
                log.error("Failed to schedule cron job for workflow {}: {}", trigger.getWorkflow().getId(), e.getMessage());
                throw new RuntimeException("Failed to activate cron trigger: " + e.getMessage(), e);
            }
        } else if (trigger.getType() == TriggerType.WEBHOOK) {
            trigger.setActive(true);
            triggerRepository.save(trigger);
        }
    }

    public void deactivateTrigger(Trigger trigger) {
        if (trigger.getType() == TriggerType.CRON) {
            pauseQuartzJob(trigger.getWorkflow().getId());
        }
        trigger.setActive(false);
        triggerRepository.save(trigger);
    }

    private Workflow getOwnedWorkflow(String userEmail, UUID workflowId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + userEmail));
        return workflowRepository.findByIdAndUserId(workflowId, user.getId())
                .orElseThrow(() -> new EntityNotFoundException("Workflow not found: " + workflowId));
    }

    public void validateWebhookSignature(UUID workflowId, String signature, String rawBody) {
        Trigger trigger = triggerRepository.findByWorkflowId(workflowId)
                .orElseThrow(() -> new EntityNotFoundException("No trigger for workflow: " + workflowId));

        if (trigger.getType() != TriggerType.WEBHOOK) {
            throw new IllegalArgumentException("Workflow trigger is not WEBHOOK type");
        }

        if (!trigger.isActive()) {
            throw new IllegalStateException("Webhook trigger is not active. Publish the workflow first.");
        }

        if (signature == null || signature.isBlank()) {
            throw new IllegalArgumentException("Missing webhook signature. Provide X-Hub-Signature-256 header.");
        }

        if (trigger.getWebhookSecret() == null || trigger.getWebhookSecret().isBlank()) {
            throw new IllegalStateException("Webhook trigger has no secret configured");
        }

        signature = signature.trim().toLowerCase();

        String expected = "sha256=" + computeHmac(trigger.getWebhookSecret(), rawBody).toLowerCase();
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                                   signature.getBytes(StandardCharsets.UTF_8))) {
            throw new IllegalArgumentException("Invalid webhook signature");
        }
    }

    private String computeHmac(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new RuntimeException("HMAC computation failed", e);
        }
    }

    private void scheduleQuartzJob(Trigger trigger) throws SchedulerException {
        UUID workflowId = trigger.getWorkflow().getId();
        String jobKey = "workflow-" + workflowId;

        JobDetail jobDetail = JobBuilder.newJob(WorkflowCronJob.class)
                .withIdentity(jobKey, "workflows")
                .usingJobData("workflowId", workflowId.toString())
                .storeDurably()
                .build();

        CronTrigger cronTrigger = TriggerBuilder.newTrigger()
                .withIdentity("trigger-" + workflowId, "workflows")
                .withSchedule(CronScheduleBuilder.cronSchedule(trigger.getCronExpression()))
                .build();

        if (scheduler.checkExists(new JobKey(jobKey, "workflows"))) {
            scheduler.deleteJob(new JobKey(jobKey, "workflows"));
        }

        scheduler.scheduleJob(jobDetail, cronTrigger);
        trigger.setQuartzJobKey(jobKey);
        log.info("Scheduled cron job for workflow {}: {}", workflowId, trigger.getCronExpression());
    }

    private void pauseQuartzJob(UUID workflowId) {
        try {
            scheduler.pauseJob(new JobKey("workflow-" + workflowId, "workflows"));
        } catch (SchedulerException e) {
            log.warn("Could not pause quartz job for workflow {}: {}", workflowId, e.getMessage());
        }
    }

    private void removeQuartzJob(UUID workflowId) {
        try {
            scheduler.deleteJob(new JobKey("workflow-" + workflowId, "workflows"));
        } catch (SchedulerException e) {
            log.warn("Could not delete quartz job for workflow {}: {}", workflowId, e.getMessage());
        }
    }

    private TriggerResponse toResponse(Trigger t) {
        String webhookUrl = t.getType() == TriggerType.WEBHOOK
                ? "/api/webhooks/" + t.getWorkflow().getId()
                : null;
        return TriggerResponse.builder()
                .id(t.getId())
                .workflowId(t.getWorkflow().getId())
                .type(t.getType())
                .webhookSecretConfigured(t.getWebhookSecret() != null && !t.getWebhookSecret().isBlank())
                .cronExpression(t.getCronExpression())
                .active(t.isActive())
                .webhookUrl(webhookUrl)
                .createdAt(t.getCreatedAt())
                .build();
    }
}
