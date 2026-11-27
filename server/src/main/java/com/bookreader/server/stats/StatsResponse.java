package com.bookreader.server.stats;

import java.time.LocalDate;
import java.util.List;

/**
 * Reading statistics for the last {@code periodDays} days.
 *
 * @param currentStreakDays days in a row with at least one reading session, ending today or yesterday
 * @param booksInProgress   books with progress above 0 and below 99%
 * @param booksFinished     books read to at least 99%
 */
public record StatsResponse(
        int periodDays,
        long totalMinutes,
        int sessionsCount,
        int pagesRead,
        int currentStreakDays,
        long booksInProgress,
        long booksFinished,
        List<DailyStat> daily) {

    public record DailyStat(LocalDate date, long minutes, int pagesRead) {
    }
}
