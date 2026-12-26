package com.krikbuzz.controller;

import com.jayway.jsonpath.JsonPath;
import com.krikbuzz.dto.NewBall;
import com.krikbuzz.entity.Match;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.service.BallService;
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
 * Contract tests for POST /predictions and GET /leaderboard (rule M4).
 * Each test makes its own match with 1 over per innings, and bowls the balls itself.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PredictionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private BallService ballService;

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

    private ResultActions predict(String matchId, String token, int innings, int over, String bucket) throws Exception {
        return mockMvc.perform(post("/api/matches/" + matchId + "/predictions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"innings\":" + innings + ",\"over\":" + over + ",\"bucket\":\"" + bucket + "\"}"));
    }

    private void bowl(String matchId, int innings, int over, int runs) {
        ballService.addBall(matchId, new NewBall(innings, over, runs, null, false, "Batter", "Bowler"));
    }

    @Test
    void withoutTokenIs401() throws Exception {
        mockMvc.perform(post("/api/matches/demo/predictions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"innings\":1,\"over\":1,\"bucket\":\"0-5\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongBucketIs400() throws Exception {
        newMatch("pred-bad");
        predict("pred-bad", fanToken("pred-bad@test.com"), 1, 1, "7-9").andExpect(status().isBadRequest());
    }

    @Test
    void predictBeforeTheOverThenItIsLocked() throws Exception {
        newMatch("pred-lock");
        predict("pred-lock", fanToken("pred-lock1@test.com"), 1, 1, "6-10")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bucket").value("6-10"))
                .andExpect(jsonPath("$.points").doesNotExist());

        bowl("pred-lock", 1, 1, 1);   // over 1 has started

        predict("pred-lock", fanToken("pred-lock2@test.com"), 1, 1, "0-5").andExpect(status().isConflict());
    }

    @Test
    void onePredictionPerFanPerOver() throws Exception {
        newMatch("pred-twice");
        String token = fanToken("pred-twice@test.com");
        predict("pred-twice", token, 1, 1, "0-5").andExpect(status().isCreated());
        predict("pred-twice", token, 1, 1, "11+").andExpect(status().isConflict());
    }

    @Test
    void onlyTheNextOverCanBePredicted() throws Exception {
        newMatch("pred-far");
        predict("pred-far", fanToken("pred-far@test.com"), 2, 1, "0-5").andExpect(status().isConflict());
    }

    @Test
    void overIsScoredAndLeaderboardRanksFans() throws Exception {
        newMatch("pred-score");
        String right = fanToken("pred-right@test.com");
        String near = fanToken("pred-near@test.com");
        String far = fanToken("pred-far2@test.com");
        predict("pred-score", right, 1, 1, "6-10").andExpect(status().isCreated());
        predict("pred-score", near, 1, 1, "0-5").andExpect(status().isCreated());
        predict("pred-score", far, 1, 1, "11+").andExpect(status().isCreated());

        for (int i = 0; i < 6; i++) {
            bowl("pred-score", 1, 1, 1);   // 6 runs in the over -> bucket "6-10"
        }

        mockMvc.perform(get("/api/matches/pred-score/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("leaderboard"))
                .andExpect(jsonPath("$.leaderboard[0].points").value(10))
                .andExpect(jsonPath("$.leaderboard[0].rank").value(1))
                .andExpect(jsonPath("$.leaderboard[1].points").value(3))
                .andExpect(jsonPath("$.leaderboard[2].points").value(3))
                .andExpect(jsonPath("$.leaderboard[2].rank").value(2));   // same points, same rank

        mockMvc.perform(get("/api/matches/pred-score/predictions/me").header("Authorization", "Bearer " + right))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.predictions[0].points").value(10));
    }

    @Test
    void afterTheGameEndsOverOneOfTheNextGameIsOpen() throws Exception {
        newMatch("pred-next");
        for (int i = 0; i < 6; i++) {
            bowl("pred-next", 1, 1, 1);   // innings 1: 6 runs
        }
        for (int i = 0; i < 6; i++) {
            bowl("pred-next", 2, 1, 0);   // innings 2: 0 runs, all 6 balls → game 1 finished
        }
        String token = fanToken("pred-next@test.com");
        predict("pred-next", token, 1, 1, "6-10")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gameNo").value(2));   // saved for the next game
        predict("pred-next", token, 1, 1, "0-5").andExpect(status().isConflict());   // once only
    }

    @Test
    void duringInnings2FansCanGuessOverOneOfTheNextGame() throws Exception {
        newMatch("pred-early");
        for (int i = 0; i < 6; i++) {
            bowl("pred-early", 1, 1, 1);   // innings 1: 6 runs
        }
        bowl("pred-early", 2, 1, 0);       // innings 2 has started
        String token = fanToken("pred-early@test.com");
        predict("pred-early", token, 1, 1, "0-5")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gameNo").value(2));   // for the next game, while this one goes on
    }

    @Test
    void myPredictionsNeedAToken() throws Exception {
        mockMvc.perform(get("/api/matches/demo/predictions/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void fanBelowTheTop20SeesOwnRank() throws Exception {
        newMatch("pred-rank");
        // 21 fans guess right (10 points each), one fan picks the bucket next to it (3 points)
        for (int i = 0; i < 21; i++) {
            predict("pred-rank", fanToken("pred-rank-top" + i + "@test.com"), 1, 1, "6-10").andExpect(status().isCreated());
        }
        String last = fanToken("pred-rank-last@test.com");
        predict("pred-rank", last, 1, 1, "11+").andExpect(status().isCreated());
        for (int i = 0; i < 6; i++) {
            bowl("pred-rank", 1, 1, 1);   // 6 runs -> bucket "6-10"
        }

        mockMvc.perform(get("/api/matches/pred-rank/leaderboard"))
                .andExpect(jsonPath("$.leaderboard.length()").value(20));   // still only the top 20

        mockMvc.perform(get("/api/matches/pred-rank/leaderboard/me").header("Authorization", "Bearer " + last))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.me.rank").value(22))     // 21 fans have more points
                .andExpect(jsonPath("$.me.points").value(3))     // "11+" is next to "6-10"
                .andExpect(jsonPath("$.me.predictions").value(1));
    }

    @Test
    void myRankIsNullBeforeTheFirstGuess() throws Exception {
        newMatch("pred-rank-none");
        mockMvc.perform(get("/api/matches/pred-rank-none/leaderboard/me")
                        .header("Authorization", "Bearer " + fanToken("pred-rank-none@test.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.me").doesNotExist());
    }

    @Test
    void myRankNeedsAToken() throws Exception {
        mockMvc.perform(get("/api/matches/demo/leaderboard/me")).andExpect(status().isUnauthorized());
    }
}
