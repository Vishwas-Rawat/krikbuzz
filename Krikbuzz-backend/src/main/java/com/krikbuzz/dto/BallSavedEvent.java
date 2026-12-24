package com.krikbuzz.dto;

/** "A new ball was saved." BallService publishes it; the WebSocket hub listens and sends it to fans. */
public record BallSavedEvent(BallDto ball) {
}
