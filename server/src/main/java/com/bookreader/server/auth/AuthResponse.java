package com.bookreader.server.auth;

import java.time.Instant;

import com.bookreader.server.user.UserDto;

public record AuthResponse(String accessToken, String tokenType, Instant expiresAt, UserDto user) {
}
