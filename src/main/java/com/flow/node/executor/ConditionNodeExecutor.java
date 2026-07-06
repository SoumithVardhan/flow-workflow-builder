package com.flow.node.executor;

import com.flow.node.model.Node;
import com.flow.node.model.NodeType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
@Slf4j
public class ConditionNodeExecutor implements NodeExecutor {

    @Override
    public NodeType getNodeType() {
        return NodeType.CONDITION;
    }

    @Override
    public NodeExecutionResult execute(Node node, NodeExecutionContext context) {
        Map<String, Object> config = node.getConfig();
        if (config == null) throw new IllegalArgumentException("CONDITION node requires config");

        String field = (String) config.get("field");
        if (field == null || field.isBlank()) {
            return NodeExecutionResult.builder()
                    .success(false)
                    .errorMessage("CONDITION node requires non-blank 'field' in config")
                    .build();
        }

        String operator = ((String) config.getOrDefault("operator", "EQUALS")).toUpperCase();
        Object expectedValue = config.get("value");
        String trueBranchId = (String) config.get("trueBranchNodeId");
        String falseBranchId = (String) config.get("falseBranchNodeId");

        Map<String, Object> data = context.getData();
        boolean fieldPresent = data != null && data.containsKey(field);
        Object actualValue = data != null ? data.get(field) : null;
        boolean conditionMet = evaluate(actualValue, fieldPresent, operator, expectedValue);

        log.debug("Condition evaluation: field={} op={} expected={} actual={} result={}",
                field, operator, expectedValue, actualValue, conditionMet);

        UUID nextNodeId;
        try {
            nextNodeId = null;
            if (conditionMet && trueBranchId != null) {
                nextNodeId = UUID.fromString(trueBranchId);
            } else if (!conditionMet && falseBranchId != null) {
                nextNodeId = UUID.fromString(falseBranchId);
            }
        } catch (IllegalArgumentException e) {
            return NodeExecutionResult.builder()
                    .success(false)
                    .errorMessage("Invalid branch node id in CONDITION config")
                    .build();
        }

        return NodeExecutionResult.builder()
                .success(true)
                .outputData(context.getData())
                .nextNodeId(nextNodeId)
                .build();
    }

    private boolean evaluate(Object actual, boolean fieldPresent, String operator, Object expected) {
        if ("EXISTS".equals(operator)) {
            return fieldPresent || actual != null;
        }
        if ("NOT_EXISTS".equals(operator)) {
            return !(fieldPresent || actual != null);
        }

        if (actual == null) return false;
        String actualStr = String.valueOf(actual);
        String expectedStr = expected != null ? String.valueOf(expected) : "";

        return switch (operator) {
            case "EQUALS" -> actualStr.equals(expectedStr);
            case "NOT_EQUALS" -> !actualStr.equals(expectedStr);
            case "CONTAINS" -> actualStr.contains(expectedStr);
            case "STARTS_WITH" -> actualStr.startsWith(expectedStr);
            case "ENDS_WITH" -> actualStr.endsWith(expectedStr);
            case "GREATER_THAN" -> {
                try { yield Double.parseDouble(actualStr) > Double.parseDouble(expectedStr); }
                catch (NumberFormatException e) { yield false; }
            }
            case "LESS_THAN" -> {
                try { yield Double.parseDouble(actualStr) < Double.parseDouble(expectedStr); }
                catch (NumberFormatException e) { yield false; }
            }
            default -> false;
        };
    }
}
