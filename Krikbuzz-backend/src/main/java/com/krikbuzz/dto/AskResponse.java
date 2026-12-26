package com.krikbuzz.dto;

/** Contract: POST /ask → { "answer": "..." } */
public record AskResponse(String answer) {
}
