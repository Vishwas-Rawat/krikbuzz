package com.krikbuzz.dto;

/** Published when an over is scored. The WebSocket hub sends the new board after commit. */
public record LeaderboardChangedEvent(LeaderboardResponse board) {
}
