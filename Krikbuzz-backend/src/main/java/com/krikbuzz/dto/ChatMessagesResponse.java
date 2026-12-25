package com.krikbuzz.dto;

import java.util.List;

/** GET /api/matches/:id/chat → { "messages": [...] }, oldest first. */
public record ChatMessagesResponse(List<ChatMessageDto> messages) {
}
