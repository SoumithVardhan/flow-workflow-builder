package com.flow.execution.dto;

import com.flow.execution.model.RunStatus;
import com.flow.node.model.NodeType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
public class NodeLogResponse {
    private UUID id;
    private UUID runId;
    private UUID nodeId;
    private String nodeName;
    private NodeType nodeType;
    private RunStatus status;
    private Map<String, Object> inputData;
    private Map<String, Object> outputData;
    private String errorMessage;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private Long durationMs;
    private Integer retryCount;
}
