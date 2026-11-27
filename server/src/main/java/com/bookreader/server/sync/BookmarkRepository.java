package com.bookreader.server.sync;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BookmarkRepository extends JpaRepository<Bookmark, UUID> {

    List<Bookmark> findByUserIdAndServerUpdatedAtAfter(UUID userId, Instant since);

    List<Bookmark> findByUserIdAndBookFingerprintInAndDeletedFalse(UUID userId, Collection<String> fingerprints);
}
