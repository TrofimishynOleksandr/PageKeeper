package com.bookreader.server.stats;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReadingSessionRepository extends JpaRepository<ReadingSession, UUID> {

    List<ReadingSession> findByUserIdAndStartedAtGreaterThanEqual(UUID userId, Instant from);
}
