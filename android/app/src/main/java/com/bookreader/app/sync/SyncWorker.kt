package com.bookreader.app.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.bookreader.app.BookReaderApp
import com.bookreader.app.data.repo.SyncResult

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as BookReaderApp).container
        return when (container.syncRepository.sync()) {
            SyncResult.Success, SyncResult.NotLoggedIn -> Result.success()
            is SyncResult.Retry -> if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
            is SyncResult.Failed -> Result.failure()
        }
    }

    companion object {
        private const val MAX_ATTEMPTS = 5
    }
}
