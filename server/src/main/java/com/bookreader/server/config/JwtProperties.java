package com.bookreader.server.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT settings from application.yml (app.jwt.*).
 *
 * @param secret HMAC key, at least 32 characters
 * @param ttl    how long an access token stays valid
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, Duration ttl) {
}
