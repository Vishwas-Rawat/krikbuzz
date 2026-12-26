package com.krikbuzz.component;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/** No real AI is called here: only the parts we decide ourselves. */
class AiClientTest {

    private final AiClient client = new AiClient("test", "http://localhost:1", "",
            "openai/gpt-oss-20b, openai/gpt-oss-120b,qwen/qwen3-32b", "low", 1000);

    @Test
    void eachModelGetsTheRightReasoningSetting() {
        assertEquals("low", client.effortFor("openai/gpt-oss-20b"));   // our setting
        assertEquals("none", client.effortFor("qwen/qwen3-32b"));      // qwen: no thinking
        assertEquals("", client.effortFor("gemini-3.5-flash-lite"));   // others: not sent
    }

    @Test
    void withoutAKeyTheAiIsOffAndReturnsNull() {
        assertFalse(client.isEnabled());
        assertNull(client.complete("rules", "hello", 10));
    }
}
