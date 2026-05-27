package com.flow.node.dto;

import com.flow.node.model.NodeType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
public class NodeResponse {
    private UUID id;
    private UUID workflowId;
    private String name;
    private NodeType type;
    private Map<String, Object> config;
    private Integer position;
    private UUID nextNodeId;
    private LocalDateTime createdAt;
}
