package com.bookreader.server.stats;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.bookreader.server.sync.BookProgress;
import com.bookreader.server.sync.BookProgressRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class StatsServiceTest {

    private static final UUID USER = UUID.randomUUID();
    private static final String FP = "b".repeat(64);
    private static final ZoneId KYIV = ZoneId.of("Europe/Kyiv");

    @Test
    void streakCountsConsecutiveDaysEndingTodayOrYesterday() {
        LocalDate today = LocalDate.of(2026, 11, 20);
        int[] x = {1, 0, 1};

        assertThat(StatsService.streak(Map.of(today, x, today.minusDays(1), x, today.minusDays(3), x), today)).isEqualTo(2);
        assertThat(StatsService.streak(Map.of(today.minusDays(1), x, today.minusDays(2), x), today)).isEqualTo(2);
        assertThat(StatsService.streak(Map.of(today.minusDays(2), x), today)).isZero();
    }

    @Test
    void aggregatesSessionsPerLocalDay() {
        // 2026-11-20 12:00 in Kyiv (UTC+2)
        Clock clock = Clock.fixed(Instant.parse("2026-11-20T10:00:00Z"), ZoneOffset.UTC);
        ReadingSessionRepository sessions = Mockito.mock(ReadingSessionRepository.class);
        BookProgressRepository books = Mockito.mock(BookProgressRepository.class);
        when(sessions.findByUserIdAndStartedAtGreaterThanEqual(eq(USER), any())).thenReturn(List.of(
                session("2026-11-20T08:00:00Z", 1200, 10),
                session("2026-11-20T09:00:00Z", 600, 5),
                // 23:30 on Nov 18 in UTC is already Nov 19 in Kyiv
                session("2026-11-18T23:30:00Z", 900, 7)));
        when(books.findByUserIdAndDeletedFalse(USER)).thenReturn(List.of(progress(0.3), progress(1.0), progress(0.0)));

        StatsResponse stats = new StatsService(sessions, books, clock).getStats(USER, 7, KYIV);

        assertThat(stats.totalMinutes()).isEqualTo(45);
        assertThat(stats.sessionsCount()).isEqualTo(3);
        assertThat(stats.pagesRead()).isEqualTo(22);
        assertThat(stats.currentStreakDays()).isEqualTo(2);
        assertThat(stats.booksInProgress()).isEqualTo(1);
        assertThat(stats.booksFinished()).isEqualTo(1);
        assertThat(stats.daily()).hasSize(7);
        assertThat(stats.daily().get(6)).isEqualTo(new StatsResponse.DailyStat(LocalDate.of(2026, 11, 20), 30, 15));
        assertThat(stats.daily().get(5)).isEqualTo(new StatsResponse.DailyStat(LocalDate.of(2026, 11, 19), 15, 7));
    }

    private static ReadingSession session(String startedAt, int seconds, int pages) {
        return new ReadingSession(UUID.randomUUID(), USER, FP, Instant.parse(startedAt), seconds, pages, Instant.now());
    }

    private static BookProgress progress(double value) {
        BookProgress p = new BookProgress(UUID.randomUUID(), USER, FP);
        p.setProgress(value);
        return p;
    }
}
