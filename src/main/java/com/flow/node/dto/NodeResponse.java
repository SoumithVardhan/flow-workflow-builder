package com.flow.node.dto;

import com.flow.node.model.NodeType;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Getter
@Builder
public class NodeResponse {
    private UUID id;
    private UUID workflowId;
    private String name;
    private NodeType type;
    /**
     * Node-specific configuration. The expected shape of this map varies depending on the
     * node's {@code type} (e.g. HTTP_REQUEST expects "url"/"method"/"headers"/"body",
     * CONDITION expects "field"/"operator"/"value"/branch node ids, DELAY expects
     * "delaySeconds", NOTIFY expects "provider"/"message"/etc.). See {@link NodeType}
     * for the full list of node types and the corresponding executor for the exact keys.
     */
    private Map<String, Object> config;
    private Integer position;
    private UUID nextNodeId;
    private LocalDateTime createdAt;
}
