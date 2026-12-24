package com.krikbuzz.dto;

import java.util.List;

/** GET /api/matches/:id/predictions/me -> { "predictions": [...] }, newest first */
public record PredictionsResponse(List<PredictionDto> predictions) {
}
