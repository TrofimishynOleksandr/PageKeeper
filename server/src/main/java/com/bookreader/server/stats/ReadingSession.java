package com.bookreader.server.stats;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One continuous period of reading, recorded by the app when the reader screen is closed. */
@Entity
@Table(name = "reading_sessions")
public class ReadingSession {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "book_fingerprint", nullable = false, length = 64)
    private String bookFingerprint;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "duration_seconds", nullable = false)
    private int durationSeconds;

    @Column(name = "pages_read", nullable = false)
    private int pagesRead;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected ReadingSession() {
    }

    public ReadingSession(UUID id, UUID userId, String bookFingerprint, Instant startedAt,
                          int durationSeconds, int pagesRead, Instant receivedAt) {
        this.id = id;
        this.userId = userId;
        this.bookFingerprint = bookFingerprint;
        this.startedAt = startedAt;
        this.durationSeconds = durationSeconds;
        this.pagesRead = pagesRead;
        this.receivedAt = receivedAt;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getBookFingerprint() { return bookFingerprint; }
    public Instant getStartedAt() { return startedAt; }
    public int getDurationSeconds() { return durationSeconds; }
    public int getPagesRead() { return pagesRead; }
    public Instant getReceivedAt() { return receivedAt; }
}
