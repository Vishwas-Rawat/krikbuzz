package com.krikbuzz.security;

import com.krikbuzz.entity.Role;
import com.krikbuzz.entity.User;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Unit test: no Spring, no database. Just the token logic. */
class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-at-least-32-characters";

    private User userWithId(long id, Role role) {
        User user = new User("ravi@test.com", "hash", "Ravi", null, null, role);
        ReflectionTestUtils.setField(user, "id", id);   // id is normally set by the database
        return user;
    }

    @Test
    void tokenCarriesIdEmailAndRole() {
        JwtService jwtService = new JwtService(SECRET, 60_000);

        String token = jwtService.createToken(userWithId(7L, Role.ADMIN));
        AuthUser authUser = jwtService.parseToken(token);

        assertThat(authUser.id()).isEqualTo(7L);
        assertThat(authUser.email()).isEqualTo("ravi@test.com");
        assertThat(authUser.role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void changedTokenIsRejected() {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        String token = jwtService.createToken(userWithId(7L, Role.FAN));

        String tampered = token.substring(0, token.length() - 2) + "xx";

        assertThatThrownBy(() -> jwtService.parseToken(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenFromAnotherSecretIsRejected() {
        String token = new JwtService(SECRET, 60_000).createToken(userWithId(7L, Role.FAN));
        JwtService other = new JwtService("a-completely-different-secret-of-32-plus-chars", 60_000);

        assertThatThrownBy(() -> other.parseToken(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwtService = new JwtService(SECRET, -1_000);   // already expired
        String token = jwtService.createToken(userWithId(7L, Role.FAN));

        assertThatThrownBy(() -> jwtService.parseToken(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void shortSecretFailsAtStartup() {
        assertThatThrownBy(() -> new JwtService("too-short", 60_000)).isInstanceOf(IllegalStateException.class);
    }
}
