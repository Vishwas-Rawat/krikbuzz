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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Contract tests for POST /api/matches/:id/simulate (ADMIN only). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SimulateControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MatchRepository matchRepository;

    private String adminToken() throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@test.com\",\"password\":\"admin12345\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String fanToken(String email) throws Exception {
        String body = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"secret123\",\"name\":\"Fan\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String simulate(String matchId, String token, String action) throws Exception {
        return mockMvc.perform(post("/api/matches/" + matchId + "/simulate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"" + action + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void withoutTokenIs401() throws Exception {
        mockMvc.perform(post("/api/matches/demo/simulate"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void fanIs403() throws Exception {
        mockMvc.perform(post("/api/matches/demo/simulate")
                        .header("Authorization", "Bearer " + fanToken("sim-fan@test.com")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminWithoutBodyPlaysOneBall() throws Exception {
        matchRepository.save(new Match("sim-step", "Team A", "Team B", 5));

        mockMvc.perform(post("/api/matches/sim-step/simulate")
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("step"))
                .andExpect(jsonPath("$.ball.type").value("ball"))
                .andExpect(jsonPath("$.ball.seq").value(1))
                .andExpect(jsonPath("$.ball.innings").value(1))
                .andExpect(jsonPath("$.ball.over").value(1));
    }

    @Test
    void resetStartsNewGameButSeqKeepsGoing() throws Exception {
        matchRepository.save(new Match("sim-reset", "Team A", "Team B", 5));
        String token = adminToken();

        simulate("sim-reset", token, "step");                       // seq 1, game 1
        String reset = simulate("sim-reset", token, "reset");
        assertThat((Integer) JsonPath.read(reset, "$.gameNo")).isEqualTo(2);

        String step = simulate("sim-reset", token, "step");
        assertThat((Integer) JsonPath.read(step, "$.ball.seq")).isEqualTo(2);   // not 1 again
        assertThat((Integer) JsonPath.read(step, "$.ball.gameNo")).isEqualTo(2);
    }

    @Test
    void matchLoopsForeverAndSeqAlwaysGoesUp() throws Exception {
        // 1 over per innings so a full game is short. 60 balls = several games.
        matchRepository.save(new Match("sim-loop", "Team A", "Team B", 1));
        String token = adminToken();

        long lastSeq = 0;
        int lastGame = 1;
        for (int i = 0; i < 60; i++) {
            String step = simulate("sim-loop", token, "step");
            long seq = ((Number) JsonPath.read(step, "$.ball.seq")).longValue();
            assertThat(seq).isEqualTo(lastSeq + 1);   // +1 every time, never resets
            lastSeq = seq;
            lastGame = JsonPath.read(step, "$.ball.gameNo");
        }
        assertThat(lastGame).isGreaterThan(1);       // a new game started at least once
    }

    @Test
    void stopAndStartFlipTheSwitch() throws Exception {
        String token = adminToken();
        String stop = simulate("demo", token, "stop");
        assertThat((Boolean) JsonPath.read(stop, "$.running")).isFalse();
        String start = simulate("demo", token, "start");
        assertThat((Boolean) JsonPath.read(start, "$.running")).isTrue();
    }

    @Test
    void unknownActionIs400() throws Exception {
        mockMvc.perform(post("/api/matches/demo/simulate")
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"dance\"}"))
                .andExpect(status().isBadRequest());
    }
}
