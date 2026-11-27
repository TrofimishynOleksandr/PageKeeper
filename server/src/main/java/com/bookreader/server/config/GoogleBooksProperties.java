package com.bookreader.server.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Google Books API settings (app.google-books.*).
 *
 * @param baseUrl API root, https://www.googleapis.com/books/v1
 * @param apiKey  optional key; the API also works without one at a lower quota
 * @param timeout connect/read timeout for one request
 */
@ConfigurationProperties(prefix = "app.google-books")
public record GoogleBooksProperties(String baseUrl, String apiKey, Duration timeout) {
}
