package com.bookreader.server.sync;

import java.util.List;

import com.bookreader.server.stats.ReadingSessionDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

/**
 * One synchronization round.
 *
 * @param lastSyncAt serverTime from the previous response, or null for the first sync on this device
 * @param books      book progress changed on the device since the last sync
 * @param bookmarks  bookmarks created, changed or deleted since the last sync
 * @param sessions   finished reading sessions for statistics (sent once, ignored if repeated)
 */
public record SyncRequest(
        Long lastSyncAt,
        @Valid @Size(max = 1000) List<BookSyncDto> books,
        @Valid @Size(max = 5000) List<BookmarkSyncDto> bookmarks,
        @Valid @Size(max = 5000) List<ReadingSessionDto> sessions) {

    public List<BookSyncDto> booksOrEmpty() {
        return books == null ? List.of() : books;
    }

    public List<BookmarkSyncDto> bookmarksOrEmpty() {
        return bookmarks == null ? List.of() : bookmarks;
    }

    public List<ReadingSessionDto> sessionsOrEmpty() {
        return sessions == null ? List.of() : sessions;
    }
}
