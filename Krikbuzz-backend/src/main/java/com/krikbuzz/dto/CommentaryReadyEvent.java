package com.krikbuzz.dto;

/** A commentary line was saved. The WebSocket hub sends it to the match's fans. */
public record CommentaryReadyEvent(CommentaryDto line) {
}
