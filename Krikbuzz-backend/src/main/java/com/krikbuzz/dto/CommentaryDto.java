package com.krikbuzz.dto;

/**
 * One commentary line, for the ball with this seq. Sent on the WebSocket a moment AFTER the ball
 * ("type": "commentary"), and returned by GET /commentary. source = "AI" or "FALLBACK".
 */
public record CommentaryDto(String type, String matchId, long seq, String text, String source) {
}
