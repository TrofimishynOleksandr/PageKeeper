package com.bookreader.server.sync;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Book progress as exchanged with the app. Times are epoch milliseconds. */
public record BookSyncDto(
        @NotBlank @Pattern(regexp = "[0-9a-f]{64}", message = "must be a lowercase SHA-256 hex string") String fingerprint,
        @NotBlank @Size(max = 255) String title,
        @Size(max = 255) String author,
        @NotBlank @Pattern(regexp = "TXT|EPUB", message = "must be TXT or EPUB") String format,
        @Min(0) int position,
        @DecimalMin("0.0") @DecimalMax("1.0") double progress,
        @NotNull Long updatedAt,
        boolean deleted) {

    static BookSyncDto from(BookProgress p) {
        return new BookSyncDto(p.getFingerprint(), p.getTitle(), p.getAuthor(), p.getFormat(), p.getPosition(),
                p.getProgress(), p.getUpdatedAt().toEpochMilli(), p.isDeleted());
    }
}
