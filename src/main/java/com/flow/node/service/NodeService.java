package com.flow.node.service;

import com.flow.auth.model.User;
import com.flow.auth.repository.UserRepository;
import com.flow.node.dto.CreateNodeRequest;
import com.flow.node.dto.NodeResponse;
import com.flow.node.model.Node;
import com.flow.node.repository.NodeRepository;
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
public class NodeService {

    private final NodeRepository nodeRepository;
    private final WorkflowRepository workflowRepository;
    private final UserRepository userRepository;

    @Transactional
    public NodeResponse addNode(String userEmail, UUID workflowId, CreateNodeRequest request) {
        Workflow workflow = getDraftWorkflow(userEmail, workflowId);
        validateNextNodeId(workflowId, request.getNextNodeId());

        Node node = Node.builder()
                .workflow(workflow)
                .name(request.getName())
                .type(request.getType())
                .config(request.getConfig())
                .position(request.getPosition())
                .nextNodeId(request.getNextNodeId())
                .build();

        return toResponse(nodeRepository.save(node));
    }

    @Transactional(readOnly = true)
    public List<NodeResponse> listNodes(String userEmail, UUID workflowId) {
        getOwnedWorkflow(userEmail, workflowId);
        return nodeRepository.findByWorkflowIdOrderByPosition(workflowId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    public NodeResponse updateNode(String userEmail, UUID workflowId, UUID nodeId, CreateNodeRequest request) {
        getDraftWorkflow(userEmail, workflowId);
        validateNextNodeId(workflowId, request.getNextNodeId());

        Node node = nodeRepository.findById(nodeId)
                .filter(n -> n.getWorkflow().getId().equals(workflowId))
                .orElseThrow(() -> new EntityNotFoundException("Node not found: " + nodeId));

        node.setName(request.getName());
        node.setType(request.getType());
        node.setConfig(request.getConfig());
        node.setPosition(request.getPosition());
        node.setNextNodeId(request.getNextNodeId());

        return toResponse(nodeRepository.save(node));
    }

    @Transactional
    public void deleteNode(String userEmail, UUID workflowId, UUID nodeId) {
        getDraftWorkflow(userEmail, workflowId);

        Node node = nodeRepository.findById(nodeId)
                .filter(n -> n.getWorkflow().getId().equals(workflowId))
                .orElseThrow(() -> new EntityNotFoundException("Node not found: " + nodeId));

        List<Node> referencingNodes = nodeRepository.findByWorkflowIdOrderByPosition(workflowId).stream()
                .filter(n -> nodeId.equals(n.getNextNodeId()))
                .collect(Collectors.toList());
        for (Node referencingNode : referencingNodes) {
            referencingNode.setNextNodeId(null);
            nodeRepository.save(referencingNode);
        }

        nodeRepository.delete(node);
    }

    private void validateNextNodeId(UUID workflowId, UUID nextNodeId) {
        if (nextNodeId == null) {
            return;
        }
        boolean valid = nodeRepository.findById(nextNodeId)
                .filter(n -> n.getWorkflow().getId().equals(workflowId))
                .isPresent();
        if (!valid) {
            throw new EntityNotFoundException("nextNodeId does not reference a valid node in this workflow");
        }
    }

    private Workflow getOwnedWorkflow(String userEmail, UUID workflowId) {
        User user = getUser(userEmail);
        return workflowRepository.findByIdAndUserId(workflowId, user.getId())
                .orElseThrow(() -> new EntityNotFoundException("Workflow not found: " + workflowId));
    }

    private Workflow getDraftWorkflow(String userEmail, UUID workflowId) {
        Workflow workflow = getOwnedWorkflow(userEmail, workflowId);
        if (workflow.getStatus() != WorkflowStatus.DRAFT) {
            throw new IllegalStateException("Nodes can only be modified in DRAFT workflows");
        }
        return workflow;
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));
    }

    private NodeResponse toResponse(Node n) {
        return NodeResponse.builder()
                .id(n.getId())
                .workflowId(n.getWorkflow().getId())
                .name(n.getName())
                .type(n.getType())
                .config(n.getConfig())
                .position(n.getPosition())
                .nextNodeId(n.getNextNodeId())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
