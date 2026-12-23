package com.krikbuzz.dto;

/**
 * Body of POST /api/matches/:id/simulate (optional).
 * action: "start", "stop", "reset" or "step". No body = "step" (play one ball now).
 */
public record SimulateRequest(String action) {
}
