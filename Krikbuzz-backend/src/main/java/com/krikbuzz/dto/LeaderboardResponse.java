package com.krikbuzz.dto;

import java.util.List;

/**
 * GET /api/matches/:id/leaderboard. The same JSON is also pushed on the WebSocket after an
 * over is scored, so "type" tells it apart from ball messages.
 */
public record LeaderboardResponse(
        String type,        // always "leaderboard"
        String matchId,
        List<LeaderboardEntry> leaderboard
) {
}
