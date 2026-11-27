package com.bookreader.server.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import com.bookreader.server.common.ApiException;
import com.bookreader.server.config.JwtProperties;
import com.bookreader.server.security.JwtService;
import com.bookreader.server.user.User;
import com.bookreader.server.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-20T10:00:00Z"), ZoneOffset.UTC);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UserRepository users;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        users = Mockito.mock(UserRepository.class);
        jwtService = new JwtService(new JwtProperties("test-secret-test-secret-test-secret-123", Duration.ofDays(1)), clock);
        authService = new AuthService(users, encoder, jwtService, clock);
        when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void registerStoresNormalizedEmailAndHashedPassword() {
        AuthResponse response = authService.register(new RegisterRequest("  Reader@Example.COM ", "password123", "Олександр"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("reader@example.com");
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("password123");
        assertThat(encoder.matches("password123", saved.getValue().getPasswordHash())).isTrue();
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(jwtService.parse(response.accessToken())).isPresent();
        assertThat(response.user().displayName()).isEqualTo("Олександр");
    }

    @Test
    void registerRejectsTakenEmail() {
        when(users.existsByEmail("reader@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("reader@example.com", "password123", "R")))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT);
        verify(users, never()).save(any());
    }

    @Test
    void loginWithCorrectPasswordReturnsToken() {
        User user = new User(UUID.randomUUID(), "reader@example.com", encoder.encode("password123"), "R", clock.instant());
        when(users.findByEmail("reader@example.com")).thenReturn(Optional.of(user));

        AuthResponse response = authService.login(new LoginRequest("Reader@example.com", "password123"));

        assertThat(jwtService.parse(response.accessToken())).get().extracting(u -> u.id()).isEqualTo(user.getId());
    }

    @Test
    void loginWithWrongPasswordOrUnknownEmailFailsTheSameWay() {
        User user = new User(UUID.randomUUID(), "reader@example.com", encoder.encode("password123"), "R", clock.instant());
        when(users.findByEmail("reader@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("reader@example.com", "wrong-pass")))
                .isInstanceOf(ApiException.class).hasMessage("Invalid email or password");
        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@example.com", "password123")))
                .isInstanceOf(ApiException.class).hasMessage("Invalid email or password");
    }
}
