package com.krikbuzz.component;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Talks to the LLM. Uses the "OpenAI style" chat API, which Groq, OpenRouter and Gemini all
 * offer, so changing provider = changing AI_BASE_URL and AI_MODEL, no code change.
 *
 * Never throws: if there is no key, the AI is slow, or it fails, it returns null and the
 * caller decides what to do.
 */
@Component
public class AiClient {

    private static final Logger log = LoggerFactory.getLogger(AiClient.class);

    private final RestClient restClient;
    private final String apiKey;
    private final String model;
    private final String reasoningEffort;

    public AiClient(@Value("${app.ai.base-url}") String baseUrl,
                    @Value("${app.ai.api-key:}") String apiKey,
                    @Value("${app.ai.model}") String model,
                    @Value("${app.ai.reasoning-effort:}") String reasoningEffort,
                    @Value("${app.ai.timeout-ms:3000}") int timeoutMs) {
        // A short timeout: a fan must not wait long for their chat message
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        this.apiKey = apiKey;
        this.model = model;
        this.reasoningEffort = reasoningEffort;
    }

    /** Is a key set? Tests and a laptop without a key run with the AI off. */
    public boolean isEnabled() {
        return apiKey != null && !apiKey.isBlank();
    }

    /**
     * Sends one question and returns the AI's reply text, or null if the AI is off or failed.
     * system = our instructions, user = the text to work on (kept apart, so a fan's message
     * can't pretend to be our instructions).
     */
    public String complete(String system, String user, int maxTokens) {
        if (!isEnabled()) {
            return null;
        }
        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        body.put("temperature", 0);
        body.put("max_tokens", maxTokens);
        body.put("messages", List.of(
                Map.of("role", "system", "content", system),
                Map.of("role", "user", "content", user)
        ));
        // "Thinking" models (like gpt-oss) first write hidden reasoning, and that uses up
        // max_tokens. "low" keeps the thinking short. Only sent when AI_REASONING_EFFORT is set,
        // because models that don't think reject this field.
        if (reasoningEffort != null && !reasoningEffort.isBlank()) {
            body.put("reasoning_effort", reasoningEffort);
        }
        try {
            JsonNode reply = restClient.post()
                    .uri("/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            // Reply shape: { "choices": [ { "message": { "content": "..." } } ] }
            if (reply == null) {
                return null;
            }
            JsonNode content = reply.path("choices").path(0).path("message").path("content");
            String text = content.isTextual() ? content.asText().trim() : "";
            if (text.isEmpty()) {
                // 200 OK but no answer: usually max_tokens ran out while the model was thinking
                String finish = reply.path("choices").path(0).path("finish_reason").asText("?");
                log.warn("AI gave an empty answer (finish_reason={})", finish);
                return null;
            }
            return text;
        } catch (Exception e) {
            // Never log the key or the full request, just what went wrong
            log.warn("AI call failed: {}", e.getMessage());
            return null;
        }
    }
}
