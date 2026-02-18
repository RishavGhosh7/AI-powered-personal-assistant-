package com.productivity.agent.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.productivity.agent.config.OllamaConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class OllamaClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaClient.class);

    private final OllamaConfig config;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public OllamaClient(OllamaConfig config, ObjectMapper objectMapper) {
        this.config = config;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder()
            .baseUrl(config.getBaseUrl())
            .requestFactory(new org.springframework.http.client.SimpleClientHttpRequestFactory() {{
                setConnectTimeout(java.time.Duration.ofSeconds(config.getTimeoutSeconds()));
                setReadTimeout(java.time.Duration.ofSeconds(config.getTimeoutSeconds()));
            }})
            .build();
    }

    /**
     * Generate text from Ollama. stream=false.
     */
    public String generate(String prompt, boolean stream) {
        return generate(prompt, stream, 0.5);
    }

    /**
     * Generate with explicit temperature (0 for classification/extraction, 0.5 for summaries).
     */
    public String generate(String prompt, boolean stream, double temperature) {
        Map<String, Object> body = Map.of(
            "model", config.getModel(),
            "prompt", prompt,
            "stream", stream,
            "options", Map.of("temperature", temperature)
        );
        try {
            String response = restClient.post()
                .uri("/api/generate")
                .body(body)
                .retrieve()
                .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                    throw new HttpServerErrorException(res.getStatusCode(), "Ollama error");
                })
                .body(String.class);
            return parseResponseText(response);
        } catch (ResourceAccessException e) {
            log.error("Ollama unreachable: {}", e.getMessage());
            throw e;
        } catch (HttpClientErrorException e) {
            log.error("Ollama client error: {}", e.getMessage());
            throw e;
        }
    }

    private String parseResponseText(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode response = root.path("response");
            if (response.isMissingNode()) {
                return "";
            }
            return response.asText().trim();
        } catch (Exception e) {
            log.warn("Failed to parse Ollama response: {}", e.getMessage());
            return "";
        }
    }
}
