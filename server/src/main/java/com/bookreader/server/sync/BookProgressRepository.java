package com.bookreader.server.sync;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BookProgressRepository extends JpaRepository<BookProgress, UUID> {

    Optional<BookProgress> findByUserIdAndFingerprint(UUID userId, String fingerprint);

    List<BookProgress> findByUserIdAndServerUpdatedAtAfter(UUID userId, Instant since);

    List<BookProgress> findByUserIdAndDeletedFalse(UUID userId);
}
