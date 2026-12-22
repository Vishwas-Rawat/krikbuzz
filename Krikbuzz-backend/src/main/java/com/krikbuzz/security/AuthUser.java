package com.krikbuzz.security;

import com.krikbuzz.entity.Role;

/** Who is calling the API, read from the token. Available in controllers via @AuthenticationPrincipal. */
public record AuthUser(Long id, String email, Role role) {
}
