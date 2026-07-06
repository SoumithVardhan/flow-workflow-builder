package com.flow.trigger.repository;

import com.flow.trigger.model.Trigger;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TriggerRepository extends JpaRepository<Trigger, UUID> {
    Optional<Trigger> findByWorkflowId(UUID workflowId);
    boolean existsByWorkflowId(UUID workflowId);
    void deleteByWorkflowId(UUID workflowId);
}
