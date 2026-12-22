package com.krikbuzz.dto;

/** Reply of signup and login. Contract: { "token": "...", "user": {...} } */
public record AuthResponse(String token, UserDto user) {
}
