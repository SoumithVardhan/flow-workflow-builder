package com.flow.trigger.dto;

import com.flow.trigger.model.TriggerType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateTriggerRequest {

    @NotNull(message = "Trigger type is required")
    private TriggerType type;

    private String cronExpression;

    private String webhookSecret;
}
