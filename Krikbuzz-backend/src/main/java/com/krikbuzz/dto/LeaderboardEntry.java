package com.krikbuzz.dto;

/** One fan on the leaderboard. Fans with the same points share a rank. */
public record LeaderboardEntry(
        int rank,
        Long userId,
        String name,        // nickname if set, else the real name
        String avatar,
        long points,
        long predictions    // how many guesses they made
) {
}
