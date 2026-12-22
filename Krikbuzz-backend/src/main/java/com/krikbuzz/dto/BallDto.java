package com.krikbuzz.dto;

import java.time.Instant;

/**
 * One ball as JSON. The contract needs "type": "ball" and an increasing "seq".
 * The WebSocket will send this same shape later.
 */
public record BallDto(
        String type,
        long seq,
        String matchId,
        int gameNo,
        int innings,
        int over,
        int runs,
        String extra,      // null, "wd" or "nb"
        boolean wicket,
        String batter,
        String bowler,
        Instant createdAt
) {
}
