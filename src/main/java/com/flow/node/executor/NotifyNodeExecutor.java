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
    public NodeExecutionResult execute(Node node, NodeExecutionContext context) {
        Map<String, Object> config = node.getConfig();
        if (config == null) throw new IllegalArgumentException("NOTIFY node requires config");

        Object rawProvider = config.getOrDefault("provider", "EMAIL");
        Object rawMessage = config.getOrDefault("message", "Workflow notification");

        if (!(rawProvider instanceof String) || !(rawMessage instanceof String)) {
            return NodeExecutionResult.builder()
                    .success(false)
                    .errorMessage("NOTIFY node config 'provider' and 'message' must be strings")
                    .build();
        }

        String provider = ((String) rawProvider).toUpperCase();
        String message = (String) rawMessage;

        Map<String, Object> output = new HashMap<>();
        output.put("provider", provider);
        output.put("message", message);

        switch (provider) {
            case "EMAIL" -> {
                Object rawTo = config.get("to");
                Object rawSubject = config.getOrDefault("subject", "Flow Workflow Notification");
                if (!(rawTo instanceof String to) || to.isBlank()) {
                    return NodeExecutionResult.builder()
                            .success(false)
                            .errorMessage("NOTIFY EMAIL requires a non-blank string 'to' in config")
                            .build();
                }
                if (!(rawSubject instanceof String subject)) {
                    return NodeExecutionResult.builder()
                            .success(false)
                            .errorMessage("NOTIFY EMAIL config 'subject' must be a string")
                            .build();
                }
                try {
                    emailService.sendEmail(to, subject, message);
                } catch (Exception e) {
                    log.error("Failed to send email notification", e);
                    return NodeExecutionResult.builder()
                            .success(false)
                            .errorMessage("Failed to send email notification: " + e.getMessage())
                            .build();
                }
                output.put("to", to);
            }
            case "SLACK" -> {
                Object rawWebhookUrl = config.get("webhookUrl");
                if (!(rawWebhookUrl instanceof String webhookUrl) || webhookUrl.isBlank()) {
                    return NodeExecutionResult.builder()
                            .success(false)
                            .errorMessage("NOTIFY SLACK requires a non-blank string 'webhookUrl' in config")
                            .build();
                }
                try {
                    slackService.sendSlackMessage(webhookUrl, message);
                } catch (Exception e) {
                    log.error("Failed to send Slack notification", e);
                    return NodeExecutionResult.builder()
                            .success(false)
                            .errorMessage("Failed to send Slack notification: " + e.getMessage())
                            .build();
                }
                output.put("provider", "SLACK");
                output.put("delivered", true);
            }
            default -> {
                return NodeExecutionResult.builder()
                        .success(false)
                        .errorMessage("Unknown notification provider: " + provider + ". Use EMAIL or SLACK.")
                        .build();
            }
        }

        output.put("notified", true);
        return NodeExecutionResult.builder()
                .success(true)
                .outputData(output)
                .build();
    }
}
