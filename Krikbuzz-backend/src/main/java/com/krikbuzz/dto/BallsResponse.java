package com.krikbuzz.dto;

import java.util.List;

/** Reply of GET /api/matches/:id/balls. Contract: { "balls": [...] } */
public record BallsResponse(List<BallDto> balls) {
}
