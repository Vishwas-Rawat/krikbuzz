package com.krikbuzz.util;

import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.ExtraType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit tests for "where does the next ball go?" No Spring, no database. */
class GameStateTest {

    private static final int OVERS = 5;
    private final List<Ball> balls = new ArrayList<>();
    private long seq = 0;

    private void bowl(int innings, int runs, ExtraType extra, boolean wicket) {
        balls.add(new Ball("demo", ++seq, 1, innings, 1, runs, extra, wicket, "x", "y"));
    }

    private GameState next() {
        return GameState.next(balls, OVERS);
    }

    @Test
    void newGameStartsWithFirstBatterInOverOne() {
        GameState s = next();
        assertThat(s.isGameOver()).isFalse();
        assertThat(s.getInnings()).isEqualTo(1);
        assertThat(s.getOver()).isEqualTo(1);
        assertThat(s.getStriker()).isEqualTo("Rohit Sharma");
    }

    @Test
    void singleRunChangesStrike() {
        bowl(1, 1, null, false);
        assertThat(next().getStriker()).isEqualTo("Shubman Gill");
    }

    @Test
    void sixLegalBallsMoveToNextOverAndChangeStrike() {
        for (int i = 0; i < 6; i++) {
            bowl(1, 0, null, false);
        }
        GameState s = next();
        assertThat(s.getOver()).isEqualTo(2);
        assertThat(s.getStriker()).isEqualTo("Shubman Gill");
    }

    @Test
    void wideDoesNotMoveTheOver() {
        for (int i = 0; i < 5; i++) {
            bowl(1, 0, null, false);
        }
        bowl(1, 1, ExtraType.WD, false);
        assertThat(next().getOver()).isEqualTo(1);   // still the 6th ball of over 1 to come
    }

    @Test
    void wicketBringsInTheNextBatter() {
        bowl(1, 0, null, true);
        assertThat(next().getStriker()).isEqualTo("Virat Kohli");
    }

    @Test
    void afterAllOversInningsTwoStarts() {
        for (int i = 0; i < OVERS * 6; i++) {
            bowl(1, 1, null, false);
        }
        GameState s = next();
        assertThat(s.getInnings()).isEqualTo(2);
        assertThat(s.getOver()).isEqualTo(1);
        assertThat(s.getStriker()).isEqualTo("Travis Head");
    }

    @Test
    void tenWicketsEndTheInnings() {
        for (int i = 0; i < 10; i++) {
            bowl(1, 0, null, true);
        }
        assertThat(next().getInnings()).isEqualTo(2);
    }

    @Test
    void chasingTheTargetEndsTheGame() {
        bowl(1, 4, null, false);            // innings 1: 4 runs...
        for (int i = 0; i < 10; i++) {
            bowl(1, 0, null, true);         // ...then all out
        }
        bowl(2, 6, null, false);            // innings 2: 6 > 4, target chased
        assertThat(next().isGameOver()).isTrue();
    }

    @Test
    void secondInningsAllOversEndsTheGame() {
        for (int i = 0; i < OVERS * 6; i++) {
            bowl(1, 2, null, false);
        }
        for (int i = 0; i < OVERS * 6; i++) {
            bowl(2, 0, null, false);
        }
        assertThat(next().isGameOver()).isTrue();
    }
}
