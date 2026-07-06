package com.flow.node.executor;

import com.flow.node.model.Node;
import com.flow.node.model.NodeType;

public interface NodeExecutor {
    NodeExecutionResult execute(Node node, NodeExecutionContext context) throws Exception;
    NodeType getNodeType();
}
