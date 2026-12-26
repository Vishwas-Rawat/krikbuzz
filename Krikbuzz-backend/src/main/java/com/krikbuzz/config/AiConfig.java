package com.krikbuzz.config;

import com.krikbuzz.component.AiClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Two AI clients, because each free plan has a small daily limit:
 * - main (Groq): chat moderation and Ask the match. Few calls, must be exact.
 * - commentary (Gemini Flash Lite): one call per ball, many calls, wording can vary.
 * If the commentary key is not set, commentary just uses our template lines
 * (it never eats the main AI's limit).
 */
@Configuration
public class AiConfig {

    /** @Primary: anyone who asks for "an AiClient" without a name gets this one. */
    @Bean
    @Primary
    public AiClient aiClient(@Value("${app.ai.base-url}") String baseUrl,
                             @Value("${app.ai.api-key:}") String apiKey,
                             @Value("${app.ai.model}") String model,
                             @Value("${app.ai.reasoning-effort:}") String reasoningEffort,
                             @Value("${app.ai.timeout-ms:4000}") int timeoutMs) {
        return new AiClient("main", baseUrl, apiKey, model, reasoningEffort, timeoutMs);
    }

    /** Asked for by name: @Qualifier("commentaryAiClient"). A longer timeout: it runs on its own thread. */
    @Bean
    public AiClient commentaryAiClient(@Value("${app.ai.commentary.base-url}") String baseUrl,
                                       @Value("${app.ai.commentary.api-key:}") String apiKey,
                                       @Value("${app.ai.commentary.model}") String model,
                                       @Value("${app.ai.commentary.reasoning-effort:}") String reasoningEffort,
                                       @Value("${app.ai.commentary.timeout-ms:8000}") int timeoutMs) {
        return new AiClient("commentary", baseUrl, apiKey, model, reasoningEffort, timeoutMs);
    }
}
