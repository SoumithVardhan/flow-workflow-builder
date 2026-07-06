package com.flow.node.dto;

import com.flow.node.model.NodeType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;
import java.util.UUID;

@Data
public class CreateNodeRequest {

    @NotBlank(message = "Node name is required")
    private String name;

    @NotNull(message = "Node type is required")
    private NodeType type;

    /**
     * Node-specific configuration. The expected shape of this map varies depending on the
     * node's {@code type} (e.g. HTTP_REQUEST expects "url"/"method"/"headers"/"body",
     * CONDITION expects "field"/"operator"/"value"/branch node ids, DELAY expects
     * "delaySeconds", NOTIFY expects "provider"/"message"/etc.). See {@link NodeType}
     * for the full list of node types and the corresponding executor for the exact keys.
     */
    private Map<String, Object> config;

    @NotNull(message = "Position is required")
    @Min(value = 0, message = "Position must be non-negative")
    private Integer position;

    private UUID nextNodeId;
}
