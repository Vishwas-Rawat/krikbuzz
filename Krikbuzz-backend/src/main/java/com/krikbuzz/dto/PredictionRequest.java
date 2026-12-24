package com.krikbuzz.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Body of POST /api/matches/:id/predictions, e.g. { "innings": 1, "over": 4, "bucket": "6-10" } */
public record PredictionRequest(
        @NotNull @Min(1) @Max(2) Integer innings,
        @NotNull @Min(1) Integer over,
        @NotBlank String bucket
) {
}
