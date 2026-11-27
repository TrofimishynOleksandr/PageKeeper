package com.bookreader.server.stats;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.bookreader.server.sync.BookProgress;
import com.bookreader.server.sync.BookProgressRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StatsService {

    static final double FINISHED_THRESHOLD = 0.99;
    /** How far back to look when counting the reading streak. */
    private static final int STREAK_LOOKBACK_DAYS = 366;

    private final ReadingSessionRepository sessions;
    private final BookProgressRepository books;
    private final Clock clock;

    public StatsService(ReadingSessionRepository sessions, BookProgressRepository books, Clock clock) {
        this.sessions = sessions;
        this.books = books;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public StatsResponse getStats(UUID userId, int days, ZoneId zone) {
        LocalDate today = LocalDate.now(clock.withZone(zone));
        LocalDate lookbackStart = today.minusDays(Math.max(days, STREAK_LOOKBACK_DAYS) - 1L);

        Map<LocalDate, int[]> perDay = new HashMap<>(); // date -> {seconds, pages, sessions}
        for (ReadingSession s : sessions.findByUserIdAndStartedAtGreaterThanEqual(userId,
                lookbackStart.atStartOfDay(zone).toInstant())) {
            LocalDate date = s.getStartedAt().atZone(zone).toLocalDate();
            int[] acc = perDay.computeIfAbsent(date, d -> new int[3]);
            acc[0] += s.getDurationSeconds();
            acc[1] += s.getPagesRead();
            acc[2] += 1;
        }

        List<StatsResponse.DailyStat> daily = new ArrayList<>();
        long totalSeconds = 0;
        int totalPages = 0;
        int sessionsCount = 0;
        for (LocalDate date = today.minusDays(days - 1L); !date.isAfter(today); date = date.plusDays(1)) {
            int[] acc = perDay.getOrDefault(date, new int[3]);
            daily.add(new StatsResponse.DailyStat(date, acc[0] / 60, acc[1]));
            totalSeconds += acc[0];
            totalPages += acc[1];
            sessionsCount += acc[2];
        }

        List<BookProgress> library = books.findByUserIdAndDeletedFalse(userId);
        long finished = library.stream().filter(b -> b.getProgress() >= FINISHED_THRESHOLD).count();
        long inProgress = library.stream()
                .filter(b -> b.getProgress() > 0 && b.getProgress() < FINISHED_THRESHOLD).count();

        return new StatsResponse(days, totalSeconds / 60, sessionsCount, totalPages,
                streak(perDay, today), inProgress, finished, daily);
    }

    /** Today counts if the user already read today; otherwise the streak may still continue from yesterday. */
    static int streak(Map<LocalDate, int[]> perDay, LocalDate today) {
        LocalDate day = perDay.containsKey(today) ? today : today.minusDays(1);
        int streak = 0;
        while (perDay.containsKey(day)) {
            streak++;
            day = day.minusDays(1);
        }
        return streak;
    }
}
