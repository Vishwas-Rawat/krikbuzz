package com.krikbuzz.service;

import com.krikbuzz.dto.AuthResponse;
import com.krikbuzz.dto.LoginRequest;
import com.krikbuzz.dto.SignupRequest;
import com.krikbuzz.dto.UserDto;
import com.krikbuzz.entity.Role;
import com.krikbuzz.entity.User;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.UserRepository;
import com.krikbuzz.security.JwtService;
import com.krikbuzz.util.AvatarOptions;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Signup and login logic. */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }

        String nickname = blankToNull(request.nickname());
        if (nickname != null && userRepository.existsByNicknameIgnoreCase(nickname)) {
            throw new ApiException(HttpStatus.CONFLICT, "Nickname is already taken");
        }

        String avatar = blankToNull(request.avatar());
        if (avatar != null && !AvatarOptions.isValid(avatar)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown avatar. Allowed: " + AvatarOptions.ALLOWED);
        }

        // Everyone who signs up is a FAN. Admin is only created by AdminSeeder.
        User user = new User(
                email,
                passwordEncoder.encode(request.password()),
                request.name().trim(),
                nickname,
                avatar,
                Role.FAN
        );
        user = userRepository.save(user);
        return new AuthResponse(jwtService.createToken(user), toUserDto(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        // Same message for "no such email" and "wrong password", so attackers can't
        // find out which emails are registered.
        User user = userRepository.findByEmail(normalizeEmail(request.email()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        return new AuthResponse(jwtService.createToken(user), toUserDto(user));
    }

    @Transactional(readOnly = true)
    public UserDto me(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
        return toUserDto(user);
    }

    /**
     * Turns the database User into the UserDto we send back.
     * The password hash is NOT copied, so it never leaves the server.
     * Used by signup, login and me, so it is written only once.
     */
    private UserDto toUserDto(User user) {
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

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
