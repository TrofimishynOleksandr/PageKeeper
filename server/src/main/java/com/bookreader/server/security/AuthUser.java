package com.bookreader.server.security;

import java.util.UUID;

/** Authenticated user taken from a valid JWT; injected with @AuthenticationPrincipal. */
public record AuthUser(UUID id, String email) {
}
