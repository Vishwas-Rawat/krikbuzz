package com.krikbuzz.dto;

import java.time.Instant;

/** One prediction as JSON. points is null until the over is finished. */
public record PredictionDto(
        Long id,
        String matchId,
        int gameNo,
        int innings,
        int over,
        String bucket,
        Integer points,
        Instant createdAt
) {
}
