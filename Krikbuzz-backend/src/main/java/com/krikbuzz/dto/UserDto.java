package com.krikbuzz.dto;

import com.krikbuzz.entity.User;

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
    public static UserDto from(User user) {
        return new UserDto(
                user.getId(),
                user.getEmail(),
                user.getName(),
                user.getNickname(),
                user.getDisplayName(),
                user.getAvatar(),
                user.getRole().name().toLowerCase()   // "fan" or "admin"
        );
    }
}
