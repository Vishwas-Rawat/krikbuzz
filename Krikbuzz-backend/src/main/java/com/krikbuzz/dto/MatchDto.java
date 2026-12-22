package com.krikbuzz.dto;

/** One match with its live score. lastSeq tells the frontend where to start the WebSocket. */
public record MatchDto(
        String id,
        String teamA,
        String teamB,
        String status,          // "live" or "ended"
        int oversPerInnings,
        long lastSeq,           // 0 if no ball bowled yet
        ScoreboardDto score
) {
}
