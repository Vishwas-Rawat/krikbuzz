package com.krikbuzz.dto;

/** Reply of POST /simulate. ball is only filled for "step". */
public record SimulateResponse(
        String action,
        boolean running,
        int gameNo,
        BallDto ball
) {
}
