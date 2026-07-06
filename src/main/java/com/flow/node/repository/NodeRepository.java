package com.flow.node.repository;

import com.flow.node.model.Node;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NodeRepository extends JpaRepository<Node, UUID> {
    List<Node> findByWorkflowIdOrderByPosition(UUID workflowId);
    void deleteByWorkflowId(UUID workflowId);
    boolean existsByWorkflowId(UUID workflowId);
}
