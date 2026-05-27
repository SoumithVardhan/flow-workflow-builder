package com.flow.workflow.controller;

import com.flow.common.ApiResponse;
import com.flow.workflow.dto.CreateWorkflowRequest;
import com.flow.workflow.dto.WorkflowResponse;
import com.flow.workflow.service.WorkflowService;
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
@RequestMapping("/api/workflows")
@RequiredArgsConstructor
@Tag(name = "Workflows", description = "Workflow lifecycle management")
public class WorkflowController {

    private final WorkflowService workflowService;

    @PostMapping
    @Operation(summary = "Create a new workflow in DRAFT state")
    public ResponseEntity<ApiResponse<WorkflowResponse>> create(
            @AuthenticationPrincipal UserDetails user,
            @Valid @RequestBody CreateWorkflowRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Workflow created", workflowService.create(user.getUsername(), request)));
    }

    @GetMapping
    @Operation(summary = "List all workflows for the authenticated user")
    public ResponseEntity<ApiResponse<List<WorkflowResponse>>> list(@AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(ApiResponse.success(workflowService.listByUser(user.getUsername())));
    }

    @GetMapping("/{workflowId}")
    @Operation(summary = "Get workflow by ID")
    public ResponseEntity<ApiResponse<WorkflowResponse>> get(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId) {
        return ResponseEntity.ok(ApiResponse.success(workflowService.getById(user.getUsername(), workflowId)));
    }

    @PutMapping("/{workflowId}")
    @Operation(summary = "Update a DRAFT workflow")
    public ResponseEntity<ApiResponse<WorkflowResponse>> update(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId,
            @Valid @RequestBody CreateWorkflowRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Workflow updated", workflowService.update(user.getUsername(), workflowId, request)));
    }

    @PostMapping("/{workflowId}/publish")
    @Operation(summary = "Publish workflow and activate triggers")
    public ResponseEntity<ApiResponse<WorkflowResponse>> publish(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId) {
        return ResponseEntity.ok(ApiResponse.success("Workflow published", workflowService.publish(user.getUsername(), workflowId)));
    }

    @PostMapping("/{workflowId}/pause")
    @Operation(summary = "Pause a published workflow")
    public ResponseEntity<ApiResponse<WorkflowResponse>> pause(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId) {
        return ResponseEntity.ok(ApiResponse.success("Workflow paused", workflowService.pause(user.getUsername(), workflowId)));
    }

    @PostMapping("/{workflowId}/resume")
    @Operation(summary = "Resume a paused workflow")
    public ResponseEntity<ApiResponse<WorkflowResponse>> resume(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId) {
        return ResponseEntity.ok(ApiResponse.success("Workflow resumed", workflowService.resume(user.getUsername(), workflowId)));
    }

    @DeleteMapping("/{workflowId}")
    @Operation(summary = "Delete a workflow and its trigger")
    public ResponseEntity<ApiResponse<Void>> delete(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId) {
        workflowService.delete(user.getUsername(), workflowId);
        return ResponseEntity.ok(ApiResponse.success("Workflow deleted", null));
    }
}
