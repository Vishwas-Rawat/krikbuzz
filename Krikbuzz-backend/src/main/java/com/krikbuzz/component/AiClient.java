package com.krikbuzz.component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Talks to the LLM. Uses the "OpenAI style" chat API, which Groq, OpenRouter and Gemini all
 * offer, so changing provider = changing the base URL and model, no code change.
 *
 * We make TWO of these in AiConfig: one for chat moderation and Ask (Groq), one for
 * commentary (Gemini), because each free plan has its own daily limit.
 *
 * Several models (rule: free plans have a small daily limit PER MODEL):
 * the model setting can be a list, e.g. "openai/gpt-oss-20b,openai/gpt-oss-120b,qwen/qwen3-32b".
 * We use the first one. If it answers 429 (limit used up), we rest it for 15 minutes and try
 * the next one. So 3 models of 100 calls a day = 300 calls, still free.
 *
 * Never throws: if there is no key, the AI is slow, or it fails, it returns null and the
 * caller decides what to do.
 */
public class AiClient {

    private static final Logger log = LoggerFactory.getLogger(AiClient.class);

    /** Reads the reply JSON ourselves (see complete()). */
    private static final ObjectMapper JSON = new ObjectMapper();

    private final RestClient restClient;
    private final String apiKey;
    /** How long a model rests after a 429, before we try it again. */
    static final long REST_MS = 15 * 60 * 1000;

    private final List<String> models = new ArrayList<>();
    /** model -> time (ms) until which we don't use it (it said 429) */
    private final Map<String, Long> restingUntil = new ConcurrentHashMap<>();
    private final String reasoningEffort;
    private final String name;   // "main" or "commentary", only for the logs

    public AiClient(String name, String baseUrl, String apiKey, String model, String reasoningEffort, int timeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        this.apiKey = apiKey;
        // "a,b,c" -> [a, b, c]
        for (String m : model.split(",")) {
            if (!m.isBlank()) {
                models.add(m.trim());
            }
        }
        // "none" (or empty) = don't send reasoning_effort (for models that don't think)
        this.reasoningEffort = "none".equalsIgnoreCase(reasoningEffort) ? "" : reasoningEffort;
        this.name = name;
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
        return complete(system, user, maxTokens, 0);
    }

    /**
     * Same, with a temperature: 0 = same answer every time (moderation, Ask: we want exact).
     * Higher (like 0.9) = more varied wording (commentary: a dot ball shouldn't sound the same every time).
     */
    public String complete(String system, String user, int maxTokens, double temperature) {
        if (!isEnabled()) {
            return null;
        }
        long now = System.currentTimeMillis();
        for (String model : models) {
            if (restingUntil.getOrDefault(model, 0L) > now) {
                continue;   // this one used up its limit a moment ago, skip it
            }
            try {
                return ask(model, system, user, maxTokens, temperature);
            } catch (HttpClientErrorException.TooManyRequests e) {
                // 429: this model's limit is used up. Rest it, try the next model.
                restingUntil.put(model, now + REST_MS);
                log.warn("AI ({}) model {} hit its limit (429), trying the next one", name, model);
            } catch (Exception e) {
                // Other problems (timeout, 503...): don't try more models, the fan would wait too long.
                // Never log the key or the full request, just what went wrong.
                log.warn("AI ({}) call failed: {}", name, e.getMessage());
                return null;
            }
        }
        return null;   // all models used up (or none set)
    }

    /** One call to one model. Returns the text, or null for an empty answer. Throws on HTTP errors. */
    private String ask(String model, String system, String user, int maxTokens, double temperature) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        body.put("temperature", temperature);
        body.put("max_tokens", maxTokens);
        body.put("messages", List.of(
                Map.of("role", "system", "content", system),
                Map.of("role", "user", "content", user)
        ));
        // "Thinking" models first write hidden reasoning, and that uses up max_tokens.
        // gpt-oss: our setting ("low" = short thinking). qwen3: "none" = no thinking at all.
        // Other models: not sent, because models that don't think reject this field.
        String effort = effortFor(model);
        if (!effort.isEmpty()) {
            body.put("reasoning_effort", effort);
        }
        // Read the reply as plain text first, then turn it into JSON ourselves.
        // Some providers (Gemini/Gemma) send JSON but label it "application/octet-stream",
        // and then .body(JsonNode.class) fails with "Error while extracting response".
        String raw = restClient.post()
                .uri("/chat/completions")
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);
        JsonNode reply = raw == null || raw.isBlank() ? null : JSON.readTree(raw);
        // Reply shape: { "choices": [ { "message": { "content": "..." } } ] }
        if (reply == null) {
            return null;
        }
        JsonNode content = reply.path("choices").path(0).path("message").path("content");
        String text = content.isTextual() ? content.asText() : "";
        // Some models put their thinking in the text as <think>...</think>: cut it out
        text = text.replaceAll("(?s)<think>.*?</think>", "").trim();
        if (text.isEmpty()) {
            // 200 OK but no answer: usually max_tokens ran out while the model was thinking
            String finish = reply.path("choices").path(0).path("finish_reason").asText("?");
            log.warn("AI ({}) gave an empty answer (finish_reason={})", name, finish);
            return null;
        }
        return text;
    }

    /** Which reasoning_effort to send for this model ("" = don't send it). */
    String effortFor(String model) {
        if (model.startsWith("openai/gpt-oss")) {
            return reasoningEffort;
        }
        if (model.startsWith("qwen/qwen3")) {
            return "none";
        }
        return "";
    }
}
