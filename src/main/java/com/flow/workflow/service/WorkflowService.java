package com.flow.workflow.service;

import com.flow.auth.model.User;
import com.flow.auth.repository.UserRepository;
import com.flow.trigger.repository.TriggerRepository;
import com.flow.trigger.service.TriggerService;
import com.flow.workflow.dto.CreateWorkflowRequest;
import com.flow.workflow.dto.WorkflowResponse;
import com.flow.workflow.model.Workflow;
import com.flow.workflow.model.WorkflowStatus;
import com.flow.workflow.repository.WorkflowRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WorkflowService {

    private final WorkflowRepository workflowRepository;
    private final UserRepository userRepository;
    private final TriggerRepository triggerRepository;
    private final TriggerService triggerService;

    @Transactional
    public WorkflowResponse create(String userEmail, CreateWorkflowRequest request) {
        User user = getUser(userEmail);
        Workflow workflow = Workflow.builder()
                .user(user)
                .name(request.getName())
                .description(request.getDescription())
                .status(WorkflowStatus.DRAFT)
                .build();
        return toResponse(workflowRepository.save(workflow));
    }

    @Transactional(readOnly = true)
    public List<WorkflowResponse> listByUser(String userEmail) {
        User user = getUser(userEmail);
        return workflowRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public WorkflowResponse getById(String userEmail, UUID workflowId) {
        return toResponse(findOwned(userEmail, workflowId));
    }

    @Transactional
    public WorkflowResponse update(String userEmail, UUID workflowId, CreateWorkflowRequest request) {
        Workflow workflow = findOwned(userEmail, workflowId);
        if (workflow.getStatus() != WorkflowStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT workflows can be edited. Unpublish first.");
        }
        workflow.setName(request.getName());
        workflow.setDescription(request.getDescription());
        return toResponse(workflowRepository.save(workflow));
    }

    @Transactional
    public WorkflowResponse publish(String userEmail, UUID workflowId) {
        Workflow workflow = findOwned(userEmail, workflowId);
        if (workflow.getStatus() != WorkflowStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT workflows can be published");
        }
        workflow.setStatus(WorkflowStatus.PUBLISHED);
        Workflow saved = workflowRepository.save(workflow);

        triggerRepository.findByWorkflowId(workflowId)
                .ifPresent(t -> triggerService.activateTrigger(t));

        return toResponse(saved);
    }

    @Transactional
    public WorkflowResponse pause(String userEmail, UUID workflowId) {
        Workflow workflow = findOwned(userEmail, workflowId);
        if (workflow.getStatus() != WorkflowStatus.PUBLISHED) {
            throw new IllegalStateException("Only PUBLISHED workflows can be paused");
        }
        workflow.setStatus(WorkflowStatus.PAUSED);
        Workflow saved = workflowRepository.save(workflow);

        triggerRepository.findByWorkflowId(workflowId)
                .ifPresent(t -> triggerService.deactivateTrigger(t));

        return toResponse(saved);
    }

    @Transactional
    public WorkflowResponse resume(String userEmail, UUID workflowId) {
        Workflow workflow = findOwned(userEmail, workflowId);
        if (workflow.getStatus() != WorkflowStatus.PAUSED) {
            throw new IllegalStateException("Only PAUSED workflows can be resumed");
        }
        workflow.setStatus(WorkflowStatus.PUBLISHED);
        Workflow saved = workflowRepository.save(workflow);

        triggerRepository.findByWorkflowId(workflowId)
                .ifPresent(t -> triggerService.activateTrigger(t));

        return toResponse(saved);
    }

    @Transactional
    public void delete(String userEmail, UUID workflowId) {
        Workflow workflow = findOwned(userEmail, workflowId);
        triggerRepository.findByWorkflowId(workflowId)
                .ifPresent(t -> triggerService.cleanupQuartzJob(t));
        workflowRepository.delete(workflow);
    }

    private Workflow findOwned(String userEmail, UUID workflowId) {
        User user = getUser(userEmail);
        return workflowRepository.findByIdAndUserId(workflowId, user.getId())
                .orElseThrow(() -> new EntityNotFoundException("Workflow not found: " + workflowId));
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));
    }

    public WorkflowResponse toResponse(Workflow w) {
        return WorkflowResponse.builder()
                .id(w.getId())
                .name(w.getName())
                .description(w.getDescription())
                .status(w.getStatus())
                .userId(w.getUser().getId())
                .createdAt(w.getCreatedAt())
                .updatedAt(w.getUpdatedAt())
                .build();
    }
}
