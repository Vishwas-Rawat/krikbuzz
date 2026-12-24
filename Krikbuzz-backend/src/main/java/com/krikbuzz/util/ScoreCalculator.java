package com.krikbuzz.util;

import com.krikbuzz.dto.ScoreboardDto;
import com.krikbuzz.entity.Ball;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Works out the scoreboard from a list of balls (rule M2).
 * Pure maths: no database, no Spring, so it is easy to unit test.
 */
public final class ScoreCalculator {

    private ScoreCalculator() {
    }

    /**
     * @param gameBalls all balls of ONE game, oldest first
     * @param gameNo    the game number (used when there are no balls yet)
     */
    public static ScoreboardDto score(List<Ball> gameBalls, int gameNo) {
        // The innings being played now = the innings of the newest ball (1 if nothing bowled yet)
        int innings = gameBalls.isEmpty() ? 1 : gameBalls.get(gameBalls.size() - 1).getInnings();

        int runs = 0;
        int wickets = 0;
        int legalBalls = 0;
        int firstInningsRuns = 0;
        for (Ball ball : gameBalls) {
            if (ball.getInnings() == 1) {
                firstInningsRuns += ball.getRuns();  // for the target in innings 2
            }
            if (ball.getInnings() != innings) {
                continue; // only count the current innings
            }
            runs += ball.getRuns();            // extras count as runs
            if (ball.isWicket()) {
                wickets++;
            }
            if (ball.isLegal()) {
                legalBalls++;                  // wides and no-balls do NOT count as balls
            }
        }
        // Target only exists in innings 2: team B must score 1 more than team A
        Integer target = null;
        if (innings == 2) {
            target = firstInningsRuns + 1;
        }
        return new ScoreboardDto(gameNo, innings, runs, wickets, formatOvers(legalBalls), legalBalls,
                runRate(runs, legalBalls), target);
    }

    /** 64 legal balls -> "10.4" */
    static String formatOvers(int legalBalls) {
        return (legalBalls / 6) + "." + (legalBalls % 6);
    }

    /** Runs per over, 2 decimals. 87 runs in 64 balls -> 8.16 */
    static double runRate(int runs, int legalBalls) {
        if (legalBalls == 0) {
            return 0.0;
        }
        return BigDecimal.valueOf(runs * 6L)
                .divide(BigDecimal.valueOf(legalBalls), 2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
