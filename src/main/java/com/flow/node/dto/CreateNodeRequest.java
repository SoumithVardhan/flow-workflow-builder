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

    private Map<String, Object> config;

    @NotNull(message = "Position is required")
    @Min(value = 0, message = "Position must be non-negative")
    private Integer position;

    private UUID nextNodeId;
}
