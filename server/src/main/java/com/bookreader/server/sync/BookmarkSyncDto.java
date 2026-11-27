package com.bookreader.server.sync;

import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Bookmark as exchanged with the app. Times are epoch milliseconds. */
public record BookmarkSyncDto(
        @NotNull UUID id,
        @NotNull @Pattern(regexp = "[0-9a-f]{64}", message = "must be a lowercase SHA-256 hex string") String bookFingerprint,
        @Min(0) int position,
        @Size(max = 500) String snippet,
        @NotNull Long createdAt,
        @NotNull Long updatedAt,
        boolean deleted) {

    static BookmarkSyncDto from(Bookmark b) {
        return new BookmarkSyncDto(b.getId(), b.getBookFingerprint(), b.getPosition(), b.getSnippet(),
                b.getCreatedAt().toEpochMilli(), b.getUpdatedAt().toEpochMilli(), b.isDeleted());
    }
}
