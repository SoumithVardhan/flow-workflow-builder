package com.flow.notification;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class SlackService {

    private final WebClient webClient;

    public void sendSlackMessage(String webhookUrl, String message) {
        try {
            webClient.post()
                    .uri(webhookUrl)
                    .bodyValue(Map.of("text", message))
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(10))
                    .block();
            log.info("Slack message sent to webhook");
        } catch (WebClientResponseException e) {
            log.error("Slack webhook rejected: status={}, body={}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException("Slack delivery failed: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("Failed to send Slack message: {}", e.getMessage());
            throw new RuntimeException("Slack delivery failed: " + e.getMessage(), e);
        }
    }
}
