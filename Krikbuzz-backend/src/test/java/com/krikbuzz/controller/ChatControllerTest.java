package com.krikbuzz.controller;

import com.jayway.jsonpath.JsonPath;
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
 * Contract tests for POST /chat (rule M5): 201, 429 and 422.
 * The AI has no key in tests, so only the bad-word list moderates here.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MatchRepository matchRepository;

    private void newMatch(String id) {
        matchRepository.save(new Match(id, "Team A", "Team B", 1));
    }

    private String fanToken(String email) throws Exception {
        String body = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"secret123\",\"name\":\"Fan\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private ResultActions send(String matchId, String token, String text) throws Exception {
        return mockMvc.perform(post("/api/matches/" + matchId + "/chat")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"" + text + "\"}"));
    }

    @Test
    void withoutTokenIs401() throws Exception {
        mockMvc.perform(post("/api/matches/demo/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"hello\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sendThenEveryoneCanReadIt() throws Exception {
        newMatch("chat-ok");
        send("chat-ok", fanToken("chat-ok@test.com"), "What a six!")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("chat"))
                .andExpect(jsonPath("$.text").value("What a six!"))
                .andExpect(jsonPath("$.name").value("Fan"));

        // GET is public: no token needed
        mockMvc.perform(get("/api/matches/chat-ok/chat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages.length()").value(1))
                .andExpect(jsonPath("$.messages[0].text").value("What a six!"));
    }

    @Test
    void emptyMessageIs400() throws Exception {
        newMatch("chat-empty");
        send("chat-empty", fanToken("chat-empty@test.com"), "   ").andExpect(status().isBadRequest());
    }

    @Test
    void abuseIsBlockedWith422AndNotSaved() throws Exception {
        newMatch("chat-abuse");
        send("chat-abuse", fanToken("chat-abuse@test.com"), "you fucking idiot")
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(get("/api/matches/chat-abuse/chat"))
                .andExpect(jsonPath("$.messages.length()").value(0));
    }

    @Test
    void sixthMessageInTenSecondsIs429() throws Exception {
        newMatch("chat-fast");
        String token = fanToken("chat-fast@test.com");
        for (int i = 1; i <= 5; i++) {
            send("chat-fast", token, "message " + i).andExpect(status().isCreated());
        }
        send("chat-fast", token, "message 6").andExpect(status().isTooManyRequests());
    }

    @Test
    void unknownMatchIs404() throws Exception {
        send("no-such-match", fanToken("chat-404@test.com"), "hello").andExpect(status().isNotFound());
    }
}
