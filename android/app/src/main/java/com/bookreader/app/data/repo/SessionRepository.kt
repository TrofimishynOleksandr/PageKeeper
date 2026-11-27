package com.bookreader.app.data.repo

import com.bookreader.app.data.local.ReadingSessionDao
import com.bookreader.app.data.local.ReadingSessionEntity
import com.bookreader.app.sync.SyncScheduler

class SessionRepository(private val dao: ReadingSessionDao, private val syncScheduler: SyncScheduler) {

    /** Saves a reading session; sessions shorter than 10 seconds are ignored. */
    suspend fun record(fingerprint: String, startedAt: Long, endedAt: Long, pagesRead: Int) {
        val seconds = ((endedAt - startedAt) / 1000).toInt()
        if (seconds < MIN_SECONDS) return
        dao.insert(ReadingSessionEntity(bookFingerprint = fingerprint, startedAt = startedAt,
            durationSeconds = seconds.coerceAtMost(MAX_SECONDS), pagesRead = pagesRead.coerceAtLeast(0)))
        syncScheduler.requestSync()
    }

    companion object {
        const val MIN_SECONDS = 10
        const val MAX_SECONDS = 86_400
    }
}
