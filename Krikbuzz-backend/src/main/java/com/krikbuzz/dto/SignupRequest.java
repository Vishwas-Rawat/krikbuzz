package com.krikbuzz.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/auth/signup.
 * email, password, name come from the judges' contract. nickname and avatar are optional extras.
 */
public record SignupRequest(
        @NotBlank @Email @Size(max = 255) String email,
        // BCrypt only uses the first 72 bytes, so we cap the length
        @NotBlank @Size(min = 6, max = 72) String password,
        @NotBlank @Size(max = 100) String name,
        @Size(min = 3, max = 20)
        @Pattern(regexp = "^[A-Za-z0-9_]+$", message = "only letters, numbers and _")
        String nickname,
        String avatar
) {
}
