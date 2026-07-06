package com.flow.node.executor;

import com.flow.node.model.NodeType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class NodeExecutorFactory {

    private final Map<NodeType, NodeExecutor> executors;

    public NodeExecutorFactory(List<NodeExecutor> executorList) {
        this.executors = executorList.stream()
                .collect(Collectors.toMap(NodeExecutor::getNodeType, e -> e,
                        (a, b) -> {
                            throw new IllegalStateException("Duplicate NodeExecutor registered for type: " + a.getNodeType());
                        }));
    }

    public NodeExecutor getExecutor(NodeType type) {
        NodeExecutor executor = executors.get(type);
        if (executor == null) {
            throw new IllegalArgumentException("No executor registered for node type: " + type);
        }
        return executor;
    }
}
