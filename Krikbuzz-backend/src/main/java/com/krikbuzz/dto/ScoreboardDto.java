package com.krikbuzz.dto;

/**
 * The score of the innings being played now.
 * overs is text like "10.4" (10 overs and 4 legal balls).
 * target = innings 1 runs + 1, only in innings 2 (null in innings 1).
 */
public record ScoreboardDto(
        int gameNo,
        int innings,
        int runs,
        int wickets,
        String overs,
        int legalBalls,
        double runRate,
        Integer target
) {
}
