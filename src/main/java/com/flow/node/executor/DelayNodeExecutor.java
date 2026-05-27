package com.flow.node.executor;

import com.flow.node.model.Node;
import com.flow.node.model.NodeType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
public class DelayNodeExecutor implements NodeExecutor {

    @Override
    public NodeType getNodeType() {
        return NodeType.DELAY;
    }

    @Override
    public NodeExecutionResult execute(Node node, NodeExecutionContext context) throws InterruptedException {
        Map<String, Object> config = node.getConfig();
        if (config == null) throw new IllegalArgumentException("DELAY node requires config");

        int delaySeconds = ((Number) config.getOrDefault("delaySeconds", 1)).intValue();
        if (delaySeconds < 0) delaySeconds = 0;
        if (delaySeconds > 3600) delaySeconds = 3600; // cap at 1 hour

        log.debug("Delaying execution for {} seconds", delaySeconds);
        Thread.sleep(delaySeconds * 1000L);

        return NodeExecutionResult.builder()
                .success(true)
                .outputData(context.getData())
                .build();
    }
}
