package com.krikbuzz.dto;

/** Published after a chat message is saved. The WebSocket hub sends it to every fan of the match. */
public record ChatPostedEvent(ChatMessageDto message) {
}
