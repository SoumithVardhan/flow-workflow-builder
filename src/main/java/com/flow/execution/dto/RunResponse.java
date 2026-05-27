package com.flow.execution.dto;

import com.flow.execution.model.RunStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
public class RunResponse {
    private UUID id;
    private UUID workflowId;
    private RunStatus status;
    private String triggerType;
    private Map<String, Object> inputData;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private String errorMessage;
    private Long durationMs;
}
