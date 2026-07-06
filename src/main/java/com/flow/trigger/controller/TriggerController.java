package com.flow.trigger.controller;

import com.flow.common.ApiResponse;
import com.flow.trigger.dto.CreateTriggerRequest;
import com.flow.trigger.dto.TriggerResponse;
import com.flow.trigger.service.TriggerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/workflows/{workflowId}/trigger")
@RequiredArgsConstructor
@Tag(name = "Triggers", description = "Configure Webhook or Cron triggers for workflows")
public class TriggerController {

    private final TriggerService triggerService;

    @PostMapping
    @Operation(summary = "Configure a trigger (WEBHOOK or CRON) for a workflow")
    public ResponseEntity<ApiResponse<TriggerResponse>> createTrigger(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId,
            @Valid @RequestBody CreateTriggerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Trigger configured", triggerService.createTrigger(user.getUsername(), workflowId, request)));
    }

    @GetMapping
    @Operation(summary = "Get trigger configuration for a workflow")
    public ResponseEntity<ApiResponse<TriggerResponse>> getTrigger(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId) {
        return ResponseEntity.ok(ApiResponse.success(triggerService.getTrigger(user.getUsername(), workflowId)));
    }

    @DeleteMapping
    @Operation(summary = "Delete the trigger for a workflow")
    public ResponseEntity<ApiResponse<Void>> deleteTrigger(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable UUID workflowId) {
        triggerService.deleteTrigger(user.getUsername(), workflowId);
        return ResponseEntity.ok(ApiResponse.success("Trigger deleted", null));
    }
}
