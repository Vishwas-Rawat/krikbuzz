package com.krikbuzz.dto;

import java.util.List;

/** GET /api/matches/:id/commentary?since=40 → { "commentary": [...] } for balls after 40. */
public record CommentaryResponse(List<CommentaryDto> commentary) {
}
