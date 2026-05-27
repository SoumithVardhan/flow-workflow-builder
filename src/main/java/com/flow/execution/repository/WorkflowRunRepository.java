package com.flow.execution.repository;

import com.flow.execution.model.RunStatus;
import com.flow.execution.model.WorkflowRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkflowRunRepository extends JpaRepository<WorkflowRun, UUID> {
    List<WorkflowRun> findByWorkflowIdOrderByStartedAtDesc(UUID workflowId);
    Optional<WorkflowRun> findByIdAndWorkflowId(UUID id, UUID workflowId);
    List<WorkflowRun> findByWorkflowIdAndStatus(UUID workflowId, RunStatus status);
    long countByWorkflowIdAndStatus(UUID workflowId, RunStatus status);
}
