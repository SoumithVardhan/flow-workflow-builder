package com.flow.node.executor;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flow.node.model.Node;
import com.flow.node.model.NodeType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class HttpRequestNodeExecutor implements NodeExecutor {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    @Override
    public NodeType getNodeType() {
        return NodeType.HTTP_REQUEST;
    }

    @Override
    public NodeExecutionResult execute(Node node, NodeExecutionContext context) throws Exception {
        Map<String, Object> config = node.getConfig();
        if (config == null) throw new IllegalArgumentException("HTTP_REQUEST node requires config");

        String method = ((String) config.getOrDefault("method", "GET")).toUpperCase();
        String url = (String) config.get("url");
        if (url == null || url.isBlank()) throw new IllegalArgumentException("HTTP_REQUEST node requires 'url' in config");

        @SuppressWarnings("unchecked")
        Map<String, String> headers = (Map<String, String>) config.getOrDefault("headers", Collections.emptyMap());

        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) config.get("body");

        log.debug("Executing HTTP {} {}", method, url);

        try {
            WebClient.RequestBodySpec bodySpec = webClient
                    .method(HttpMethod.valueOf(method))
                    .uri(url)
                    .headers(h -> headers.forEach(h::set));

            String responseBody;
            if (body != null && !body.isEmpty()) {
                responseBody = bodySpec
                        .bodyValue(body)
                        .retrieve()
                        .bodyToMono(String.class)
                        .timeout(Duration.ofSeconds(30))
                        .block();
            } else {
                responseBody = bodySpec
                        .retrieve()
                        .bodyToMono(String.class)
                        .timeout(Duration.ofSeconds(30))
                        .block();
            }

            Map<String, Object> outputData;
            try {
                outputData = objectMapper.readValue(responseBody, new TypeReference<Map<String, Object>>() {});
            } catch (Exception e) {
                outputData = new HashMap<>();
                outputData.put("body", responseBody);
            }

            return NodeExecutionResult.builder()
                    .success(true)
                    .outputData(outputData)
                    .build();

        } catch (WebClientResponseException e) {
            log.error("HTTP request failed: {} {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException("HTTP " + e.getStatusCode().value() + ": " + e.getResponseBodyAsString(), e);
        }
    }
}
