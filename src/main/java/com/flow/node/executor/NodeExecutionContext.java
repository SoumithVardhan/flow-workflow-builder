package com.flow.node.executor;

import lombok.Builder;
import lombok.Data;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
public class NodeExecutionContext {
    private UUID runId;
    private UUID workflowId;
    private Map<String, Object> data;
}
