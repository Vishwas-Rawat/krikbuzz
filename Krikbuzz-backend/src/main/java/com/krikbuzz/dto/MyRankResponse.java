package com.krikbuzz.dto;

/** GET /leaderboard/me: my own row, even when I'm not in the top 20. "me" is null before my first guess. */
public record MyRankResponse(LeaderboardEntry me) {
}
