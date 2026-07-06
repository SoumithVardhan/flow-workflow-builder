package com.flow.execution.service;

import com.flow.execution.dto.NodeLogResponse;
import com.flow.execution.dto.RunResponse;
import com.flow.execution.model.NodeLog;
import com.flow.execution.model.RunStatus;
import com.flow.execution.model.WorkflowRun;
import com.flow.execution.repository.NodeLogRepository;
import com.flow.execution.repository.WorkflowRunRepository;
import com.flow.node.executor.NodeExecutionContext;
import com.flow.node.executor.NodeExecutionResult;
import com.flow.node.executor.NodeExecutor;
import com.flow.node.executor.NodeExecutorFactory;
import com.flow.node.model.Node;
import com.flow.node.repository.NodeRepository;
import com.flow.workflow.model.Workflow;
import com.flow.workflow.model.WorkflowStatus;
import com.flow.workflow.repository.WorkflowRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkflowExecutionService {

    // MAX_RETRIES retries after the initial attempt (initial + MAX_RETRIES retries = MAX_RETRIES+1 total executions)
    private static final int MAX_RETRIES = 3;

    private final WorkflowRepository workflowRepository;
    private final NodeRepository nodeRepository;
    private final WorkflowRunRepository runRepository;
    private final NodeLogRepository nodeLogRepository;
    private final NodeExecutorFactory executorFactory;

    // Self-injected proxy reference so the @Async call below goes through Spring's proxy
    // (a direct "this.runWorkflowAsync(...)" call would bypass @Async and run synchronously).
    @Lazy
    @org.springframework.beans.factory.annotation.Autowired
    private WorkflowExecutionService self;

    public UUID executeWorkflow(UUID workflowId, Map<String, Object> inputData, String triggerType) {
        log.info("Starting workflow execution: workflowId={} trigger={}", workflowId, triggerType);

        Workflow workflow = workflowRepository.findById(workflowId).orElse(null);
        if (workflow == null || workflow.getStatus() != WorkflowStatus.PUBLISHED) {
            log.warn("Workflow {} is not published or not found, skipping execution", workflowId);
            return null;
        }

        WorkflowRun run = runRepository.save(WorkflowRun.builder()
                .workflow(workflow)
                .status(RunStatus.RUNNING)
                .triggerType(triggerType)
                .inputData(inputData != null ? inputData : new HashMap<>())
                .startedAt(LocalDateTime.now())
                .build());

        self.runWorkflowAsync(workflow, run, inputData);

        return run.getId();
    }

    @Async("workflowExecutor")
    public void runWorkflowAsync(Workflow workflow, WorkflowRun run, Map<String, Object> inputData) {
        UUID workflowId = workflow.getId();

        List<Node> nodes = nodeRepository.findByWorkflowIdOrderByPosition(workflowId);
        if (nodes.isEmpty()) {
            completeRun(run, RunStatus.SUCCESS, null);
            log.info("Workflow {} completed (no nodes)", workflowId);
            return;
        }

        Map<UUID, Node> nodeMap = nodes.stream().collect(Collectors.toMap(Node::getId, n -> n));

        try {
            Node currentNode = nodes.get(0);
            Map<String, Object> currentData = inputData != null ? new HashMap<>(inputData) : new HashMap<>();
            Set<UUID> visitedNodeIds = new HashSet<>();
            boolean failed = false;

            while (currentNode != null) {
                if (!visitedNodeIds.add(currentNode.getId())) {
                    log.error("Cycle detected in workflow {} at node {}", workflowId, currentNode.getId());
                    completeRun(run, RunStatus.FAILED, "Cycle detected in workflow graph at node " + currentNode.getId());
                    failed = true;
                    break;
                }

                log.debug("Executing node: id={} type={} position={}", currentNode.getId(), currentNode.getType(), currentNode.getPosition());

                NodeLog nodeLog = nodeLogRepository.save(NodeLog.builder()
                        .run(run)
                        .node(currentNode)
                        .status(RunStatus.RUNNING)
                        .inputData(new HashMap<>(currentData))
                        .startedAt(LocalDateTime.now())
                        .retryCount(0)
                        .build());

                NodeExecutionResult result;
                try {
                    result = executeWithRetry(currentNode, currentData, run.getId(), workflowId, nodeLog);
                } catch (Exception ex) {
                    log.error("Node {} failed after all retries: {}", currentNode.getId(), ex.getMessage());
                    completeNodeLog(nodeLog, RunStatus.FAILED, null, ex.getMessage());
                    completeRun(run, RunStatus.FAILED, "Node [" + currentNode.getName() + "] failed: " + ex.getMessage());
                    return;
                }

                completeNodeLog(nodeLog, RunStatus.SUCCESS, result.getOutputData(), null);
                currentData = result.getOutputData() != null ? result.getOutputData() : new HashMap<>();

                UUID nextId = result.getNextNodeId() != null ? result.getNextNodeId() : currentNode.getNextNodeId();
                if (nextId != null && !nodeMap.containsKey(nextId)) {
                    log.error("Node execution stopped: next node {} does not exist in workflow {}", nextId, workflowId);
                    completeRun(run, RunStatus.FAILED, "Node execution stopped: next node " + nextId + " does not exist in this workflow");
                    failed = true;
                    break;
                }

                currentNode = nextId != null ? nodeMap.get(nextId) : null;
            }

            if (!failed) {
                completeRun(run, RunStatus.SUCCESS, null);
                log.info("Workflow {} completed successfully. RunId={}", workflowId, run.getId());
            }

        } catch (Exception ex) {
            log.error("Unexpected error in workflow {}: {}", workflowId, ex.getMessage(), ex);
            completeRun(run, RunStatus.FAILED, "Unexpected error: " + ex.getMessage());
        }
    }

    private NodeExecutionResult executeWithRetry(Node node, Map<String, Object> data, UUID runId, UUID wfId, NodeLog nodeLog) throws Exception {
        Exception lastException = null;

        // 1 initial attempt + MAX_RETRIES retries = MAX_RETRIES + 1 total executions (backoff has MAX_RETRIES elements)
        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            try {
                NodeExecutor executor = executorFactory.getExecutor(node.getType());
                NodeExecutionContext context = NodeExecutionContext.builder()
                        .runId(runId)
                        .workflowId(wfId)
                        .data(new HashMap<>(data))
                        .build();
                return executor.execute(node, context);
            } catch (Exception ex) {
                lastException = ex;
                if (attempt < MAX_RETRIES) {
                    long backoffMs = (long) Math.pow(2, attempt) * 1000; // 1s, 2s, 4s
                    log.warn("Node {} failed on attempt {}. Retrying in {}ms. Error: {}",
                            node.getId(), attempt + 1, backoffMs, ex.getMessage());
                    nodeLog.setRetryCount(attempt + 1);
                    nodeLogRepository.save(nodeLog);
                    // NOTE: acceptable since this runs on a dedicated async executor pool sized for concurrent
                    // workflow executions; revisit with a scheduled retry queue if throughput becomes an issue
                    Thread.sleep(backoffMs);
                }
            }
        }
        throw lastException;
    }

    private void completeNodeLog(NodeLog nodeLog, RunStatus status, Map<String, Object> outputData, String errorMessage) {
        nodeLog.setStatus(status);
        nodeLog.setOutputData(outputData);
        nodeLog.setErrorMessage(errorMessage);
        nodeLog.setEndedAt(LocalDateTime.now());
        if (nodeLog.getStartedAt() != null) {
            nodeLog.setDurationMs(java.time.Duration.between(nodeLog.getStartedAt(), nodeLog.getEndedAt()).toMillis());
        }
        nodeLogRepository.save(nodeLog);
    }

    private void completeRun(WorkflowRun run, RunStatus status, String errorMessage) {
        run.setStatus(status);
        run.setEndedAt(LocalDateTime.now());
        run.setErrorMessage(errorMessage);
        runRepository.save(run);
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<RunResponse> getRunHistory(UUID workflowId) {
        return runRepository.findByWorkflowIdOrderByStartedAtDesc(workflowId)
                .stream().map(this::toRunResponse).collect(Collectors.toList());
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public RunResponse getRun(UUID workflowId, UUID runId) {
        return runRepository.findByIdAndWorkflowId(runId, workflowId)
                .map(this::toRunResponse)
                .orElseThrow(() -> new EntityNotFoundException("Run not found: " + runId));
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<NodeLogResponse> getNodeLogs(UUID workflowId, UUID runId) {
        runRepository.findByIdAndWorkflowId(runId, workflowId)
                .orElseThrow(() -> new EntityNotFoundException("Run not found: " + runId));
        return nodeLogRepository.findByRunIdOrderByStartedAt(runId)
                .stream().map(this::toNodeLogResponse).collect(Collectors.toList());
    }

    private RunResponse toRunResponse(WorkflowRun r) {
        Long duration = null;
        if (r.getStartedAt() != null && r.getEndedAt() != null) {
            duration = java.time.Duration.between(r.getStartedAt(), r.getEndedAt()).toMillis();
        }
        return RunResponse.builder()
                .id(r.getId())
                .workflowId(r.getWorkflow().getId())
                .status(r.getStatus())
                .triggerType(r.getTriggerType())
                .inputData(r.getInputData())
                .startedAt(r.getStartedAt())
                .endedAt(r.getEndedAt())
                .errorMessage(r.getErrorMessage())
                .durationMs(duration)
                .build();
    }

    private NodeLogResponse toNodeLogResponse(NodeLog nl) {
        return NodeLogResponse.builder()
                .id(nl.getId())
                .runId(nl.getRun().getId())
                .nodeId(nl.getNode().getId())
                .nodeName(nl.getNode().getName())
                .nodeType(nl.getNode().getType())
                .status(nl.getStatus())
                .inputData(nl.getInputData())
                .outputData(nl.getOutputData())
                .errorMessage(nl.getErrorMessage())
                .startedAt(nl.getStartedAt())
                .endedAt(nl.getEndedAt())
                .durationMs(nl.getDurationMs())
                .retryCount(nl.getRetryCount())
                .build();
    }
}
