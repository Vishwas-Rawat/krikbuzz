package com.krikbuzz.controller;

import com.krikbuzz.dto.BallDto;
import com.krikbuzz.dto.NewBall;
import com.krikbuzz.entity.ExtraType;
import com.krikbuzz.entity.Match;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.service.BallService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contract tests for GET /api/matches and GET /api/matches/:id/balls?since=
 * Each test makes its own match, so tests don't affect each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MatchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private BallService ballService;

    private void newMatch(String id) {
        matchRepository.save(new Match(id, "Team A", "Team B", 5));
    }

    private BallDto bowl(String matchId, int runs, ExtraType extra, boolean wicket) {
        return ballService.addBall(matchId, new NewBall(1, 1, runs, extra, wicket, "Batter", "Bowler"));
    }

    @Test
    void matchesListIsPublicAndHasDemo() throws Exception {
        mockMvc.perform(get("/api/matches")) // no token
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matches[*].id", hasItem("demo")));
    }

    @Test
    void seqStartsAtOneAndGoesUp() {
        newMatch("seq-test");
        assertThat(bowl("seq-test", 1, null, false).seq()).isEqualTo(1);
        assertThat(bowl("seq-test", 2, null, false).seq()).isEqualTo(2);
        assertThat(bowl("seq-test", 4, null, false).seq()).isEqualTo(3);
    }

    @Test
    void ballsSinceReturnsOnlyLaterBallsInOrder() throws Exception {
        newMatch("since-test");
        bowl("since-test", 1, null, false); // seq 1
        bowl("since-test", 4, null, false); // seq 2
        bowl("since-test", 6, null, false); // seq 3

        mockMvc.perform(get("/api/matches/since-test/balls").param("since", "1")) // no token
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls", hasSize(2)))
                .andExpect(jsonPath("$.balls[0].seq").value(2))
                .andExpect(jsonPath("$.balls[0].type").value("ball"))
                .andExpect(jsonPath("$.balls[1].seq").value(3))
                .andExpect(jsonPath("$.balls[1].runs").value(6));
    }

    @Test
    void ballsWithoutSinceReturnsAll() throws Exception {
        newMatch("all-test");
        bowl("all-test", 1, null, false);
        bowl("all-test", 2, null, false);

        mockMvc.perform(get("/api/matches/all-test/balls"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls", hasSize(2)));
    }

    @Test
    void scoreboardSkipsWidesInOvers() throws Exception {
        newMatch("score-test");
        bowl("score-test", 4, null, false);
        bowl("score-test", 1, ExtraType.WD, false);
        bowl("score-test", 0, null, true);

        mockMvc.perform(get("/api/matches/score-test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score.runs").value(5))
                .andExpect(jsonPath("$.score.wickets").value(1))
                .andExpect(jsonPath("$.score.overs").value("0.2"))
                .andExpect(jsonPath("$.lastSeq").value(3))
                .andExpect(jsonPath("$.balls").doesNotExist());
    }

    @Test
    void newGameKeepsSeqGoingButResetsScore() throws Exception {
        newMatch("loop-test");
        bowl("loop-test", 6, null, false); // game 1, seq 1

        Match match = matchRepository.findById("loop-test").orElseThrow();
        match.startNextGame();
        matchRepository.save(match);

        BallDto next = bowl("loop-test", 1, null, false); // game 2
        assertThat(next.seq()).isEqualTo(2);       // seq never resets
        assertThat(next.gameNo()).isEqualTo(2);

        mockMvc.perform(get("/api/matches/loop-test"))
                .andExpect(jsonPath("$.score.gameNo").value(2))
                .andExpect(jsonPath("$.score.runs").value(1)); // game 1's six is not counted
    }

    @Test
    void unknownMatchIs404() throws Exception {
        mockMvc.perform(get("/api/matches/no-such-match/balls"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Match not found"));
    }
}
