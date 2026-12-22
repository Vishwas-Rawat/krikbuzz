package com.krikbuzz.service;

import com.krikbuzz.dto.LoginRequest;
import com.krikbuzz.dto.SignupRequest;
import com.krikbuzz.entity.Role;
import com.krikbuzz.entity.User;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.UserRepository;
import com.krikbuzz.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit test with Mockito: fake repository, fake encoder, fake JWT service. */
class AuthServiceTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtService = mock(JwtService.class);
        authService = new AuthService(userRepository, passwordEncoder, jwtService);

        when(passwordEncoder.encode(any())).thenReturn("hashed");
        when(jwtService.createToken(any())).thenReturn("token");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void signupSavesLowercaseEmailHashedPasswordAndFanRole() {
        authService.signup(new SignupRequest("  Ravi@Test.COM ", "secret123", "Ravi", null, null));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("ravi@test.com");
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.FAN);
    }

    @Test
    void signupRejectsExistingEmail() {
        when(userRepository.existsByEmail("ravi@test.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.signup(new SignupRequest("ravi@test.com", "secret123", "Ravi", null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(userRepository, never()).save(any());
    }

    @Test
    void signupRejectsTakenNickname() {
        when(userRepository.existsByNicknameIgnoreCase("SixerKing")).thenReturn(true);

        assertThatThrownBy(() -> authService.signup(new SignupRequest("a@test.com", "secret123", "A", "SixerKing", null)))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void signupRejectsUnknownAvatar() {
        assertThatThrownBy(() -> authService.signup(new SignupRequest("a@test.com", "secret123", "A", null, "dragon")))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void loginWithUnknownEmailGives401() {
        when(userRepository.findByEmail("nobody@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@test.com", "x")))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void loginWithWrongPasswordGives401() {
        User user = new User("ravi@test.com", "hashed", "Ravi", null, null, Role.FAN);
        when(userRepository.findByEmail("ravi@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("ravi@test.com", "wrong")))
                .isInstanceOf(ApiException.class);
    }
}
