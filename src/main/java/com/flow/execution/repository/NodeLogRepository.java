package com.flow.execution.repository;

import com.flow.execution.model.NodeLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NodeLogRepository extends JpaRepository<NodeLog, UUID> {
    List<NodeLog> findByRunIdOrderByStartedAt(UUID runId);
    List<NodeLog> findByNodeIdOrderByStartedAtDesc(UUID nodeId);
}
