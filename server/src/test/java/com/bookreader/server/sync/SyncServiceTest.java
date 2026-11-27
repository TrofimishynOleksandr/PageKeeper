package com.bookreader.server.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.bookreader.server.stats.ReadingSession;
import com.bookreader.server.stats.ReadingSessionDto;
import com.bookreader.server.stats.ReadingSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class SyncServiceTest {

    private static final String FP = "a".repeat(64);
    private static final Instant NOW = Instant.parse("2026-11-20T10:00:00Z");
    private static final UUID USER = UUID.randomUUID();

    private BookProgressRepository books;
    private BookmarkRepository bookmarks;
    private ReadingSessionRepository sessions;
    private SyncService service;

    @BeforeEach
    void setUp() {
        books = Mockito.mock(BookProgressRepository.class);
        bookmarks = Mockito.mock(BookmarkRepository.class);
        sessions = Mockito.mock(ReadingSessionRepository.class);
        service = new SyncService(books, bookmarks, sessions, Clock.fixed(NOW, ZoneOffset.UTC));
        when(books.findByUserIdAndFingerprint(any(), any())).thenReturn(Optional.empty());
        when(bookmarks.findById(any())).thenReturn(Optional.empty());
    }

    private static BookSyncDto book(long updatedAt, int position) {
        return new BookSyncDto(FP, "Лісова пісня", "Леся Українка", "EPUB", position, 0.5, updatedAt, false);
    }

    private static BookProgress stored(long updatedAt, int position) {
        BookProgress p = new BookProgress(UUID.randomUUID(), USER, FP);
        p.setTitle("Лісова пісня");
        p.setFormat("EPUB");
        p.setPosition(position);
        p.setUpdatedAt(Instant.ofEpochMilli(updatedAt));
        p.setServerUpdatedAt(Instant.ofEpochMilli(updatedAt));
        return p;
    }

    @Test
    void newBookIsStoredWithServerTime() {
        SyncResponse response = service.sync(USER, new SyncRequest(null, List.of(book(1000, 42)), null, null));

        ArgumentCaptor<BookProgress> saved = ArgumentCaptor.forClass(BookProgress.class);
        verify(books).save(saved.capture());
        assertThat(saved.getValue().getPosition()).isEqualTo(42);
        assertThat(saved.getValue().getServerUpdatedAt()).isEqualTo(NOW);
        assertThat(response.serverTime()).isEqualTo(NOW.toEpochMilli());
    }

    @Test
    void newerChangeFromDeviceWins() {
        BookProgress existing = stored(1000, 10);
        when(books.findByUserIdAndFingerprint(USER, FP)).thenReturn(Optional.of(existing));

        service.sync(USER, new SyncRequest(5L, List.of(book(2000, 99)), null, null));

        assertThat(existing.getPosition()).isEqualTo(99);
        verify(books).save(existing);
    }

    @Test
    void olderChangeFromDeviceIsIgnored() {
        BookProgress existing = stored(3000, 10);
        when(books.findByUserIdAndFingerprint(USER, FP)).thenReturn(Optional.of(existing));

        service.sync(USER, new SyncRequest(5L, List.of(book(2000, 99)), null, null));

        assertThat(existing.getPosition()).isEqualTo(10);
        verify(books, never()).save(any());
    }

    @Test
    void bookImportedOnAnotherPhoneGetsServerProgressAndBookmarks() {
        BookProgress existing = stored(3000, 777);
        when(books.findByUserIdAndFingerprint(USER, FP)).thenReturn(Optional.of(existing));
        Bookmark saved = new Bookmark(UUID.randomUUID(), USER);
        saved.setBookFingerprint(FP);
        saved.setCreatedAt(Instant.ofEpochMilli(100));
        saved.setUpdatedAt(Instant.ofEpochMilli(100));
        when(bookmarks.findByUserIdAndBookFingerprintInAndDeletedFalse(USER, List.of(FP))).thenReturn(List.of(saved));

        // freshly imported book: updatedAt = 0, lastSyncAt is recent so the old records would not be returned otherwise
        SyncResponse response = service.sync(USER, new SyncRequest(NOW.toEpochMilli() - 1, List.of(book(0, 0)), null, null));

        verify(books, never()).save(any());
        assertThat(response.books()).singleElement().extracting(BookSyncDto::position).isEqualTo(777);
        assertThat(response.bookmarks()).singleElement().extracting(BookmarkSyncDto::id).isEqualTo(saved.getId());
    }

    @Test
    void bookmarkOfAnotherUserIsNeverOverwritten() {
        UUID id = UUID.randomUUID();
        Bookmark foreign = new Bookmark(id, UUID.randomUUID());
        when(bookmarks.findById(id)).thenReturn(Optional.of(foreign));

        service.sync(USER, new SyncRequest(5L, null,
                List.of(new BookmarkSyncDto(id, FP, 10, "text", 1000L, 2000L, false)), null));

        verify(bookmarks, never()).save(any());
    }

    @Test
    void repeatedReadingSessionIsSavedOnlyOnce() {
        UUID id = UUID.randomUUID();
        when(sessions.existsById(id)).thenReturn(true);

        service.sync(USER, new SyncRequest(5L, null, null, List.of(new ReadingSessionDto(id, FP, 1000L, 600, 12))));

        verify(sessions, never()).save(any(ReadingSession.class));
    }

    @Test
    void firstSyncDoesNotSendDeletedRecordsButLaterSyncsDo() {
        BookProgress deleted = stored(1000, 0);
        deleted.setDeleted(true);
        when(books.findByUserIdAndServerUpdatedAtAfter(eq(USER), any())).thenReturn(List.of(deleted));

        assertThat(service.sync(USER, new SyncRequest(null, null, null, null)).books()).isEmpty();
        assertThat(service.sync(USER, new SyncRequest(500L, null, null, null)).books())
                .singleElement().extracting(BookSyncDto::deleted).isEqualTo(true);
    }
}
