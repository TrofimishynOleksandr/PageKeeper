package com.bookreader.server.sync;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.bookreader.server.stats.ReadingSession;
import com.bookreader.server.stats.ReadingSessionDto;
import com.bookreader.server.stats.ReadingSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Two-way synchronization: stores what the device sent and returns what changed on the server since the
 * device's last sync. Conflicts are resolved by "last write wins" using the device-side change time.
 * When the server's version of a book wins (for example, the book was just imported on a second phone and
 * sent with updatedAt = 0), the response also contains that version and the book's bookmarks, so the
 * device catches up even if those records changed long before lastSyncAt.
 */
@Service
public class SyncService {

    private final BookProgressRepository books;
    private final BookmarkRepository bookmarks;
    private final ReadingSessionRepository sessions;
    private final Clock clock;

    public SyncService(BookProgressRepository books, BookmarkRepository bookmarks,
                       ReadingSessionRepository sessions, Clock clock) {
        this.books = books;
        this.bookmarks = bookmarks;
        this.sessions = sessions;
        this.clock = clock;
    }

    @Transactional
    public SyncResponse sync(UUID userId, SyncRequest request) {
        Instant now = clock.instant().truncatedTo(ChronoUnit.MILLIS);

        List<BookProgress> serverWins = new ArrayList<>();
        for (BookSyncDto dto : request.booksOrEmpty()) {
            applyBook(userId, dto, now).ifPresent(serverWins::add);
        }
        request.bookmarksOrEmpty().forEach(dto -> applyBookmark(userId, dto, now));
        request.sessionsOrEmpty().forEach(dto -> saveSession(userId, dto, now));

        boolean firstSync = request.lastSyncAt() == null;
        Instant since = firstSync ? Instant.EPOCH : Instant.ofEpochMilli(request.lastSyncAt());

        Map<String, BookSyncDto> changedBooks = new LinkedHashMap<>();
        books.findByUserIdAndServerUpdatedAtAfter(userId, since).stream()
                .filter(b -> !(firstSync && b.isDeleted()))
                .forEach(b -> changedBooks.put(b.getFingerprint(), BookSyncDto.from(b)));
        serverWins.forEach(b -> changedBooks.putIfAbsent(b.getFingerprint(), BookSyncDto.from(b)));

        Map<UUID, BookmarkSyncDto> changedBookmarks = new LinkedHashMap<>();
        bookmarks.findByUserIdAndServerUpdatedAtAfter(userId, since).stream()
                .filter(b -> !(firstSync && b.isDeleted()))
                .forEach(b -> changedBookmarks.put(b.getId(), BookmarkSyncDto.from(b)));
        if (!serverWins.isEmpty()) {
            List<String> fingerprints = serverWins.stream().map(BookProgress::getFingerprint).toList();
            bookmarks.findByUserIdAndBookFingerprintInAndDeletedFalse(userId, fingerprints)
                    .forEach(b -> changedBookmarks.putIfAbsent(b.getId(), BookmarkSyncDto.from(b)));
        }

        return new SyncResponse(now.toEpochMilli(), List.copyOf(changedBooks.values()),
                List.copyOf(changedBookmarks.values()));
    }

    /** Stores the device's version if it is newer; otherwise returns the server's version that won. */
    private Optional<BookProgress> applyBook(UUID userId, BookSyncDto dto, Instant now) {
        Instant changedAt = Instant.ofEpochMilli(dto.updatedAt());
        BookProgress book = books.findByUserIdAndFingerprint(userId, dto.fingerprint())
                .orElseGet(() -> new BookProgress(UUID.randomUUID(), userId, dto.fingerprint()));
        if (book.getUpdatedAt() != null && !changedAt.isAfter(book.getUpdatedAt())) {
            return Optional.of(book); // the server already has a newer (or the same) version
        }
        book.setTitle(dto.title());
        book.setAuthor(dto.author());
        book.setFormat(dto.format());
        book.setPosition(dto.position());
        book.setProgress(dto.progress());
        book.setDeleted(dto.deleted());
        book.setUpdatedAt(changedAt);
        book.setServerUpdatedAt(now);
        books.save(book);
        return Optional.empty();
    }

    private void applyBookmark(UUID userId, BookmarkSyncDto dto, Instant now) {
        Instant changedAt = Instant.ofEpochMilli(dto.updatedAt());
        Optional<Bookmark> existing = bookmarks.findById(dto.id());
        if (existing.isPresent() && !existing.get().getUserId().equals(userId)) {
            return; // id belongs to another user; never touch foreign data
        }
        Bookmark bookmark = existing.orElseGet(() -> new Bookmark(dto.id(), userId));
        if (bookmark.getUpdatedAt() != null && !changedAt.isAfter(bookmark.getUpdatedAt())) {
            return;
        }
        bookmark.setBookFingerprint(dto.bookFingerprint());
        bookmark.setPosition(dto.position());
        bookmark.setSnippet(dto.snippet());
        bookmark.setCreatedAt(Instant.ofEpochMilli(dto.createdAt()));
        bookmark.setDeleted(dto.deleted());
        bookmark.setUpdatedAt(changedAt);
        bookmark.setServerUpdatedAt(now);
        bookmarks.save(bookmark);
    }

    private void saveSession(UUID userId, ReadingSessionDto dto, Instant now) {
        if (sessions.existsById(dto.id())) {
            return; // already received in an earlier sync
        }
        sessions.save(new ReadingSession(dto.id(), userId, dto.bookFingerprint(),
                Instant.ofEpochMilli(dto.startedAt()), dto.durationSeconds(), dto.pagesRead(), now));
    }
}
