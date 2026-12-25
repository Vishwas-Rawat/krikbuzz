package com.krikbuzz.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/matches/:id/chat, e.g. { "text": "What a six!" } */
public record ChatRequest(
        @NotBlank(message = "Message can't be empty")
        @Size(max = 300, message = "Message can be at most 300 characters")
        String text
) {
}
