package com.flow.execution.controller;

import com.flow.common.ApiResponse;
import com.flow.execution.dto.NodeLogResponse;
import com.flow.execution.dto.RunResponse;
import com.flow.execution.service.WorkflowExecutionService;
import com.flow.workflow.service.WorkflowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/workflows/{workflowId}")
@RequiredArgsConstructor
@Tag(name = "Execution", description = "Manually trigger and inspect workflow runs")
public class ExecutionController {

    private final WorkflowExecutionService executionService;
    private final WorkflowService workflowService;

    @PostMapping("/execute")
    @Operation(summary = "Manually trigger a workflow execution")
    public ResponseEntity<ApiResponse<String>> execute(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId,
            @RequestBody(required = false) HashMap<String, Object> inputData) {
        workflowService.getById(user.getUsername(), workflowId); // ownership check
        executionService.executeWorkflow(workflowId, inputData != null ? inputData : new HashMap<>(), "MANUAL");
        return ResponseEntity.ok(ApiResponse.success("Workflow execution started", workflowId.toString()));
    }

    @GetMapping("/runs")
    @Operation(summary = "Get execution history for a workflow")
    public ResponseEntity<ApiResponse<List<RunResponse>>> getRuns(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId) {
        workflowService.getById(user.getUsername(), workflowId); // ownership check
        return ResponseEntity.ok(ApiResponse.success(executionService.getRunHistory(workflowId)));
    }

    @GetMapping("/runs/{runId}")
    @Operation(summary = "Get details of a specific run")
    public ResponseEntity<ApiResponse<RunResponse>> getRun(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId,
            @PathVariable UUID runId) {
        workflowService.getById(user.getUsername(), workflowId); // ownership check
        return ResponseEntity.ok(ApiResponse.success(executionService.getRun(workflowId, runId)));
    }

    @GetMapping("/runs/{runId}/logs")
    @Operation(summary = "Get per-node logs for a run")
    public ResponseEntity<ApiResponse<List<NodeLogResponse>>> getLogs(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId,
            @PathVariable UUID runId) {
        workflowService.getById(user.getUsername(), workflowId); // ownership check
        return ResponseEntity.ok(ApiResponse.success(executionService.getNodeLogs(workflowId, runId)));
    }
}
