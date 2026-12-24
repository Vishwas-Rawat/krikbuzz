package com.krikbuzz.util;

import com.krikbuzz.dto.ScoreboardDto;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.ExtraType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit tests for the scoreboard maths (rule M2). No Spring, no database. */
class ScoreCalculatorTest {

    private long seq = 0;

    private Ball ball(int innings, int over, int runs, ExtraType extra, boolean wicket) {
        return new Ball("demo", ++seq, 1, innings, over, runs, extra, wicket, "Batter", "Bowler");
    }

    @Test
    void noBallsYetIsZero() {
        ScoreboardDto s = ScoreCalculator.score(List.of(), 1);
        assertThat(s.runs()).isZero();
        assertThat(s.wickets()).isZero();
        assertThat(s.overs()).isEqualTo("0.0");
        assertThat(s.runRate()).isZero();
        assertThat(s.innings()).isEqualTo(1);
        assertThat(s.target()).isNull();   // no target in innings 1
    }

    @Test
    void sixLegalBallsMakeOneOver() {
        List<Ball> balls = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            balls.add(ball(1, 1, 1, null, false));
        }
        ScoreboardDto s = ScoreCalculator.score(balls, 1);
        assertThat(s.overs()).isEqualTo("1.0");
        assertThat(s.runs()).isEqualTo(6);
        assertThat(s.runRate()).isEqualTo(6.0);
    }

    @Test
    void widesAndNoBallsAddRunsButNotBalls() {
        List<Ball> balls = List.of(
                ball(1, 1, 4, null, false),
                ball(1, 1, 1, ExtraType.WD, false),   // wide: +1 run, not a ball
                ball(1, 1, 1, ExtraType.NB, false),   // no-ball: +1 run, not a ball
                ball(1, 1, 0, null, true)             // wicket on a legal ball
        );
        ScoreboardDto s = ScoreCalculator.score(balls, 1);
        assertThat(s.runs()).isEqualTo(6);
        assertThat(s.wickets()).isEqualTo(1);
        assertThat(s.legalBalls()).isEqualTo(2);
        assertThat(s.overs()).isEqualTo("0.2");
        assertThat(s.runRate()).isEqualTo(18.0); // 6 runs * 6 / 2 balls
    }

    @Test
    void onlyTheCurrentInningsIsCounted() {
        List<Ball> balls = List.of(
                ball(1, 1, 6, null, false),
                ball(1, 1, 6, null, true),
                ball(2, 1, 2, null, false)            // newest ball is innings 2
        );
        ScoreboardDto s = ScoreCalculator.score(balls, 1);
        assertThat(s.innings()).isEqualTo(2);
        assertThat(s.runs()).isEqualTo(2);
        assertThat(s.wickets()).isZero();
        assertThat(s.target()).isEqualTo(13);  // innings 1 made 12, so 13 to win
    }

    @Test
    void teamBWinsWhenTargetIsPassed() {
        List<Ball> balls = List.of(
                ball(1, 1, 4, null, false),            // India 4
                ball(2, 1, 6, null, true),             // Australia 6 for 1, target 5 passed
                ball(2, 1, 0, null, false)
        );
        assertThat(ScoreCalculator.result(balls, 1, "India", "Australia"))
                .isEqualTo("Australia won by 9 wickets");
    }

    @Test
    void teamAWinsWhenOversRunOut() {
        List<Ball> balls = new ArrayList<>();
        balls.add(ball(1, 1, 6, null, false));          // India 6
        for (int i = 0; i < 6; i++) {
            balls.add(ball(2, 1, i == 0 ? 1 : 0, null, false));  // Australia 1 in 1 over
        }
        assertThat(ScoreCalculator.result(balls, 1, "India", "Australia"))
                .isEqualTo("India won by 5 runs");
    }

    @Test
    void levelScoresAreATie() {
        List<Ball> balls = new ArrayList<>();
        balls.add(ball(1, 1, 3, null, false));          // India 3
        for (int i = 0; i < 6; i++) {
            balls.add(ball(2, 1, i < 3 ? 1 : 0, null, false));   // Australia 3
        }
        assertThat(ScoreCalculator.result(balls, 1, "India", "Australia")).isEqualTo("Match tied");
    }

    @Test
    void unfinishedGameHasNoResult() {
        List<Ball> balls = List.of(ball(1, 1, 4, null, false), ball(2, 1, 1, null, false));
        assertThat(ScoreCalculator.result(balls, 5, "India", "Australia")).isNull();
    }

    @Test
    void oversAndRunRateFormat() {
        assertThat(ScoreCalculator.formatOvers(64)).isEqualTo("10.4");
        assertThat(ScoreCalculator.runRate(87, 64)).isEqualTo(8.16);
    }
}
