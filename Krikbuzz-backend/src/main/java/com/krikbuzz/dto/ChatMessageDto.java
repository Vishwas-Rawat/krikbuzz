package com.krikbuzz.dto;

import java.time.Instant;

/**
 * One chat message, as the API returns it and as it is pushed on the WebSocket.
 * "type" is always "chat", so the frontend can tell it apart from balls and the leaderboard.
 */
public record ChatMessageDto(
        String type,
        Long id,
        String matchId,
        Long userId,
        String name,        // nickname if set, else the real name
        String avatar,
        String text,
        Instant createdAt
) {
}
