package com.flow.trigger.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flow.common.ApiResponse;
import com.flow.execution.service.WorkflowExecutionService;
import com.flow.trigger.service.TriggerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/webhooks")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Webhook Receiver", description = "Public webhook endpoint to trigger workflows")
public class WebhookController {

    private final TriggerService triggerService;
    private final WorkflowExecutionService executionService;
    private final ObjectMapper objectMapper;

    @PostMapping("/{workflowId}")
    @Operation(summary = "Trigger a workflow via webhook (HMAC-SHA256 validated)", security = {})
    public ResponseEntity<ApiResponse<Map<String, Object>>> handleWebhook(
            @PathVariable UUID workflowId,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature,
            @RequestBody String rawBody) {

        log.info("Webhook received for workflow: {}", workflowId);

        triggerService.validateWebhookSignature(workflowId, signature, rawBody);

        Map<String, Object> payload;
        try {
            payload = objectMapper.readValue(rawBody, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.warn("Invalid JSON payload for webhook on workflow {}: {}", workflowId, e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid JSON payload"));
        }

        executionService.executeWorkflow(workflowId, payload, "WEBHOOK");

        Map<String, Object> result = new HashMap<>();
        result.put("workflowId", workflowId.toString());
        result.put("triggered", true);

        return ResponseEntity.ok(ApiResponse.success("Workflow triggered", result));
    }
}
