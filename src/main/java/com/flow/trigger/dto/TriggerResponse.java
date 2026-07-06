package com.flow.trigger.dto;

import com.flow.trigger.model.TriggerType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class TriggerResponse {
    private UUID id;
    private UUID workflowId;
    private TriggerType type;
    private boolean webhookSecretConfigured;
    private String cronExpression;
    private boolean active;
    private String webhookUrl;
    private LocalDateTime createdAt;
}
