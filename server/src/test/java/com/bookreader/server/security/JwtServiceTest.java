package com.bookreader.server.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import com.bookreader.server.config.JwtProperties;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-123";
    private static final Instant NOW = Instant.parse("2026-11-20T10:00:00Z");

    private final JwtService service = new JwtService(new JwtProperties(SECRET, Duration.ofHours(1)),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void issuedTokenCanBeParsedBack() {
        UUID userId = UUID.randomUUID();

        JwtService.IssuedToken token = service.issue(userId, "reader@example.com");

        assertThat(token.expiresAt()).isEqualTo(NOW.plus(Duration.ofHours(1)));
        assertThat(service.parse(token.token())).contains(new AuthUser(userId, "reader@example.com"));
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = service.issue(UUID.randomUUID(), "a@b.c").token();
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");

        assertThat(service.parse(tampered)).isEmpty();
        assertThat(service.parse("not-a-jwt")).isEmpty();
    }

    @Test
    void expiredTokenIsRejected() {
        String token = service.issue(UUID.randomUUID(), "a@b.c").token();
        JwtService later = new JwtService(new JwtProperties(SECRET, Duration.ofHours(1)),
                Clock.fixed(NOW.plus(Duration.ofHours(2)), ZoneOffset.UTC));

        assertThat(later.parse(token)).isEmpty();
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String token = service.issue(UUID.randomUUID(), "a@b.c").token();
        JwtService other = new JwtService(new JwtProperties(SECRET + "-other", Duration.ofHours(1)),
                Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(other.parse(token)).isEmpty();
    }

    @Test
    void shortSecretIsNotAllowed() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties("short", Duration.ofHours(1)), Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);
    }
}
