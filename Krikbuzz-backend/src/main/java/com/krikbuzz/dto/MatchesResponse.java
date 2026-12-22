package com.krikbuzz.dto;

import java.util.List;

/** Reply of GET /api/matches: { "matches": [...] } (same style as the balls reply). */
public record MatchesResponse(List<MatchDto> matches) {
}
