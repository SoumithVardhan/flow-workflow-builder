package com.flow.node.controller;

import com.flow.common.ApiResponse;
import com.flow.node.dto.CreateNodeRequest;
import com.flow.node.dto.NodeResponse;
import com.flow.node.service.NodeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/workflows/{workflowId}/nodes")
@RequiredArgsConstructor
@Tag(name = "Nodes", description = "Manage nodes within a workflow")
public class NodeController {

    private final NodeService nodeService;

    @PostMapping
    @Operation(summary = "Add a node to a DRAFT workflow")
    public ResponseEntity<ApiResponse<NodeResponse>> addNode(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId,
            @Valid @RequestBody CreateNodeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Node added", nodeService.addNode(user.getUsername(), workflowId, request)));
    }

    @GetMapping
    @Operation(summary = "List all nodes in a workflow (ordered by position)")
    public ResponseEntity<ApiResponse<List<NodeResponse>>> listNodes(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId) {
        return ResponseEntity.ok(ApiResponse.success(nodeService.listNodes(user.getUsername(), workflowId)));
    }

    @PutMapping("/{nodeId}")
    @Operation(summary = "Update a node in a DRAFT workflow")
    public ResponseEntity<ApiResponse<NodeResponse>> updateNode(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId,
            @PathVariable UUID nodeId,
            @Valid @RequestBody CreateNodeRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Node updated", nodeService.updateNode(user.getUsername(), workflowId, nodeId, request)));
    }

    @DeleteMapping("/{nodeId}")
    @Operation(summary = "Delete a node from a DRAFT workflow")
    public ResponseEntity<ApiResponse<Void>> deleteNode(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId,
            @PathVariable UUID nodeId) {
        nodeService.deleteNode(user.getUsername(), workflowId, nodeId);
        return ResponseEntity.ok(ApiResponse.success("Node deleted", null));
    }
}
