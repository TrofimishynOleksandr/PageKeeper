package com.bookreader.server.sync;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Bookmark; its id is generated on the phone so the same bookmark is never duplicated. */
@Entity
@Table(name = "bookmarks")
public class Bookmark {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "book_fingerprint", nullable = false, length = 64)
    private String bookFingerprint;

    @Column(nullable = false)
    private int position;

    @Column(length = 500)
    private String snippet;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(nullable = false)
    private boolean deleted;

    @Column(name = "server_updated_at", nullable = false)
    private Instant serverUpdatedAt;

    protected Bookmark() {
    }

    public Bookmark(UUID id, UUID userId) {
        this.id = id;
        this.userId = userId;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getBookFingerprint() { return bookFingerprint; }
    public void setBookFingerprint(String bookFingerprint) { this.bookFingerprint = bookFingerprint; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
    public String getSnippet() { return snippet; }
    public void setSnippet(String snippet) { this.snippet = snippet; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }
    public Instant getServerUpdatedAt() { return serverUpdatedAt; }
    public void setServerUpdatedAt(Instant serverUpdatedAt) { this.serverUpdatedAt = serverUpdatedAt; }
}
