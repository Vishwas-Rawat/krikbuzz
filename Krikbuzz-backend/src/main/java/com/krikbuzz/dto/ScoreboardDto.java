package com.krikbuzz.dto;

/**
 * The score of the innings being played now.
 * overs is text like "10.4" (10 overs and 4 legal balls).
 */
public record ScoreboardDto(
        int gameNo,
        int innings,
        int runs,
        int wickets,
        String overs,
        int legalBalls,
        double runRate
) {
}
