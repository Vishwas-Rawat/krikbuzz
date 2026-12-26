package com.krikbuzz.controller;

import com.krikbuzz.entity.Match;
import com.krikbuzz.repository.MatchRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contract: POST /ask {question} → { "answer": "..." }. AI is off in tests, so the answers
 * come from our own facts (or a refusal) — never a made-up number.
 * Each test uses its own X-Forwarded-For IP, so the rate limits don't mix.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MatchRepository matchRepository;

    private ResultActions ask(String matchId, String ip, String question) throws Exception {
        return mockMvc.perform(post("/api/matches/" + matchId + "/ask")
                .header("X-Forwarded-For", ip)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"" + question + "\"}"));
    }

    @Test
    void answersWithoutLogin() throws Exception {
        matchRepository.save(new Match("ask-ok", "India", "Australia", 5));
        ask("ask-ok", "10.0.0.1", "What is the score?")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("No ball has been bowled yet in this game."));
    }

    @Test
    void refusesWhatTheDataCantAnswer() throws Exception {
        matchRepository.save(new Match("ask-no", "India", "Australia", 5));
        ask("ask-no", "10.0.0.2", "Who will win the next World Cup?")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Sorry, I can only answer from this match's data, and it doesn't have that."));
    }

    @Test
    void emptyQuestionIs400() throws Exception {
        ask("demo", "10.0.0.3", "  ").andExpect(status().isBadRequest());
    }

    @Test
    void unknownMatchIs404() throws Exception {
        ask("no-such-match", "10.0.0.4", "score?").andExpect(status().isNotFound());
    }

    @Test
    void eleventhQuestionIn30SecondsIs429() throws Exception {
        matchRepository.save(new Match("ask-fast", "India", "Australia", 5));
        for (int i = 0; i < 10; i++) {
            ask("ask-fast", "10.0.0.5", "score?").andExpect(status().isOk());
        }
        ask("ask-fast", "10.0.0.5", "score?").andExpect(status().isTooManyRequests());
    }

    @Test
    void commentaryListIsPublic() throws Exception {
        matchRepository.save(new Match("ask-comm", "India", "Australia", 5));
        mockMvc.perform(get("/api/matches/ask-comm/commentary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commentary").isArray());
    }
}
