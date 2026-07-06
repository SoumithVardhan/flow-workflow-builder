package com.flow.node.executor;

import lombok.Builder;
import lombok.Getter;

import java.util.Map;
import java.util.UUID;

@Getter
@Builder
public class NodeExecutionResult {
    private boolean success;
    private Map<String, Object> outputData;
    private String errorMessage;
    private UUID nextNodeId;
}
