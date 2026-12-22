package com.krikbuzz.dto;


/** The user data we send back. Never includes the password hash. */
public record UserDto(
        Long id,
        String email,
        String name,
        String nickname,
        String displayName,
        String avatar,
        String role
) {
}
