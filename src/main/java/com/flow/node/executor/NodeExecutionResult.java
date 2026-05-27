package com.flow.node.executor;

import lombok.Builder;
import lombok.Data;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
public class NodeExecutionResult {
    private boolean success;
    private Map<String, Object> outputData;
    private String errorMessage;
    private UUID nextNodeId;
}
