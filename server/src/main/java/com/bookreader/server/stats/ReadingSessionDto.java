package com.bookreader.server.stats;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Reading session sent by the app. startedAt is epoch milliseconds. */
public record ReadingSessionDto(
        @NotNull UUID id,
        @NotNull @Pattern(regexp = "[0-9a-f]{64}", message = "must be a lowercase SHA-256 hex string") String bookFingerprint,
        @NotNull Long startedAt,
        @Min(1) @Max(86_400) int durationSeconds,
        @Min(0) @Max(10_000) int pagesRead) {
}
