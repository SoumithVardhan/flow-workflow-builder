package com.flow.node.executor;

import com.flow.node.model.Node;
import com.flow.node.model.NodeType;
import com.flow.notification.EmailService;
import com.flow.notification.SlackService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotifyNodeExecutor implements NodeExecutor {

    private final EmailService emailService;
    private final SlackService slackService;

    @Override
    public NodeType getNodeType() {
        return NodeType.NOTIFY;
    }

    @Override
    public NodeExecutionResult execute(Node node, NodeExecutionContext context) throws Exception {
        Map<String, Object> config = node.getConfig();
        if (config == null) throw new IllegalArgumentException("NOTIFY node requires config");

        String provider = ((String) config.getOrDefault("provider", "EMAIL")).toUpperCase();
        String message = (String) config.getOrDefault("message", "Workflow notification");

        Map<String, Object> output = new HashMap<>();
        output.put("provider", provider);
        output.put("message", message);

        switch (provider) {
            case "EMAIL" -> {
                String to = (String) config.get("to");
                String subject = (String) config.getOrDefault("subject", "Flow Workflow Notification");
                if (to == null || to.isBlank()) throw new IllegalArgumentException("NOTIFY EMAIL requires 'to' in config");
                emailService.sendEmail(to, subject, message);
                output.put("to", to);
            }
            case "SLACK" -> {
                String webhookUrl = (String) config.get("webhookUrl");
                if (webhookUrl == null || webhookUrl.isBlank()) throw new IllegalArgumentException("NOTIFY SLACK requires 'webhookUrl' in config");
                slackService.sendSlackMessage(webhookUrl, message);
                output.put("webhookUrl", webhookUrl);
            }
            default -> throw new IllegalArgumentException("Unknown notification provider: " + provider + ". Use EMAIL or SLACK.");
        }

        output.put("notified", true);
        return NodeExecutionResult.builder()
                .success(true)
                .outputData(output)
                .build();
    }
}
