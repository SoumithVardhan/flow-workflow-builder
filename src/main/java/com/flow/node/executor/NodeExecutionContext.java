package com.flow.node.executor;

import lombok.Builder;
import lombok.Getter;

import java.util.Map;
import java.util.UUID;

@Getter
@Builder
public class NodeExecutionContext {
    private UUID runId;
    private UUID workflowId;
    private Map<String, Object> data;
}
