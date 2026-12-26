package com.krikbuzz.util;

import com.krikbuzz.dto.ScoreboardDto;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.ExtraType;
import com.krikbuzz.util.PredictionRules.Slot;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit tests for the prediction rules (rule M4). No Spring, no database. */
class PredictionRulesTest {

    private ScoreboardDto score(int innings, int runs, int wickets, int legalBalls, Integer target) {
        return new ScoreboardDto(1, innings, runs, wickets, "", legalBalls, 0.0, target);
    }

    private Ball ball(int innings, int over, ExtraType extra) {
        return new Ball("demo", 1, 1, innings, over, 1, extra, false, "Batter", "Bowler");
    }

    @Test
    void bucketsForRuns() {
        assertThat(PredictionRules.bucketFor(0)).isEqualTo("0-5");
        assertThat(PredictionRules.bucketFor(5)).isEqualTo("0-5");
        assertThat(PredictionRules.bucketFor(6)).isEqualTo("6-10");
        assertThat(PredictionRules.bucketFor(10)).isEqualTo("6-10");
        assertThat(PredictionRules.bucketFor(11)).isEqualTo("11+");
    }

    @Test
    void tenForRightThreeForNextZeroForFar() {
        assertThat(PredictionRules.points("6-10", "6-10")).isEqualTo(10);
        assertThat(PredictionRules.points("0-5", "6-10")).isEqualTo(3);
        assertThat(PredictionRules.points("11+", "6-10")).isEqualTo(3);
        assertThat(PredictionRules.points("0-5", "11+")).isZero();
    }

    @Test
    void firstOverIsOpenBeforeAnyBall() {
        assertThat(PredictionRules.openOver(score(1, 0, 0, 0, null), null, 5)).isEqualTo(new Slot(1, 1));
    }

    @Test
    void duringAnOverTheNextOneIsOpen() {
        // 14 legal balls: over 3 is going on -> over 4 is open
        assertThat(PredictionRules.openOver(score(1, 20, 1, 14, null), ball(1, 3, null), 5)).isEqualTo(new Slot(1, 4));
    }

    @Test
    void afterAFullOverTheNextOneIsStillOpen() {
        // 12 legal balls, last ball was over 2 -> over 3 has not started
        assertThat(PredictionRules.openOver(score(1, 20, 1, 12, null), ball(1, 2, null), 5)).isEqualTo(new Slot(1, 3));
    }

    @Test
    void aWideStartsTheOver() {
        // 12 legal balls but a wide in over 3 was bowled -> over 3 started, over 4 open
        assertThat(PredictionRules.openOver(score(1, 21, 1, 12, null), ball(1, 3, ExtraType.WD), 5)).isEqualTo(new Slot(1, 4));
    }

    @Test
    void inLastOverOfInnings1TheSecondInningsIsOpen() {
        assertThat(PredictionRules.openOver(score(1, 40, 2, 26, null), ball(1, 5, null), 5)).isEqualTo(new Slot(2, 1));
    }

    @Test
    void allOutInInnings1OpensInnings2() {
        assertThat(PredictionRules.openOver(score(1, 30, 10, 17, null), ball(1, 3, null), 5)).isEqualTo(new Slot(2, 1));
    }

    @Test
    void finishedGameOpensOverOneOfTheNextGame() {
        Slot next = new Slot(1, 1, true);
        // target 41 reached
        assertThat(PredictionRules.openOver(score(2, 41, 3, 20, 41), ball(2, 4, null), 5)).isEqualTo(next);
        // all 5 overs of innings 2 bowled
        assertThat(PredictionRules.openOver(score(2, 30, 3, 30, 41), ball(2, 5, null), 5)).isEqualTo(next);
    }

    @Test
    void duringInnings2OverOneOfTheNextGameCanBeGuessed() {
        assertThat(PredictionRules.isNextGameFirstOver(score(2, 10, 1, 8, 41), 1, 1)).isTrue();
        assertThat(PredictionRules.isNextGameFirstOver(score(2, 10, 1, 8, 41), 2, 3)).isFalse();   // a normal over
        assertThat(PredictionRules.isNextGameFirstOver(score(1, 10, 1, 8, null), 1, 1)).isFalse(); // innings 1: no
    }

    @Test
    void inLastOverOfInnings2TheNextGameIsOpen() {
        // 26 legal balls of 30: over 5 of innings 2 is going on
        assertThat(PredictionRules.openOver(score(2, 30, 3, 26, 41), ball(2, 5, null), 5)).isEqualTo(new Slot(1, 1, true));
    }
}
