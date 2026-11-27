package com.bookreader.server.sync;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Reading progress of one book for one user. The book is identified by the SHA-256 fingerprint of its file,
 * so the same file imported on another phone gets the saved progress and bookmarks back.
 */
@Entity
@Table(name = "book_progress")
public class BookProgress {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 64)
    private String fingerprint;

    @Column(nullable = false)
    private String title;

    private String author;

    @Column(nullable = false, length = 10)
    private String format;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private double progress;

    /** When the change was made on the device; used for last-write-wins. */
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(nullable = false)
    private boolean deleted;

    /** When the server stored the change; used to find what changed since the last sync. */
    @Column(name = "server_updated_at", nullable = false)
    private Instant serverUpdatedAt;

    protected BookProgress() {
    }

    public BookProgress(UUID id, UUID userId, String fingerprint) {
        this.id = id;
        this.userId = userId;
        this.fingerprint = fingerprint;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getFingerprint() { return fingerprint; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
    public double getProgress() { return progress; }
    public void setProgress(double progress) { this.progress = progress; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }
    public Instant getServerUpdatedAt() { return serverUpdatedAt; }
    public void setServerUpdatedAt(Instant serverUpdatedAt) { this.serverUpdatedAt = serverUpdatedAt; }
}
