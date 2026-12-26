package com.krikbuzz.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/matches/:id/ask, e.g. { "question": "Who is the top scorer?" } */
public record AskRequest(
        @NotBlank(message = "Ask a question")
        @Size(max = 300, message = "Question can be at most 300 characters")
        String question
) {
}
