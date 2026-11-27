package com.bookreader.app

import android.app.Application
import com.bookreader.app.data.file.BookFileManager
import com.bookreader.app.data.local.AppDatabase
import com.bookreader.app.data.prefs.AuthStore
import com.bookreader.app.data.prefs.SettingsStore
import com.bookreader.app.data.remote.ApiClient
import com.bookreader.app.data.repo.AccountRepository
import com.bookreader.app.data.repo.BookRepository
import com.bookreader.app.data.repo.BookmarkRepository
import com.bookreader.app.data.repo.SessionRepository
import com.bookreader.app.data.repo.SyncRepository
import com.bookreader.app.sync.SyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

class BookReaderApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.syncScheduler.schedulePeriodic()
        container.syncScheduler.requestSync()
    }
}

/** Manual dependency injection: one instance of every service for the whole app. */
class AppContainer(app: Application) {
    /** For work that must finish even after a screen is closed (saving progress, sessions). */
    val appScope = CoroutineScope(SupervisorJob())

    val database = AppDatabase.create(app)
    val settingsStore = SettingsStore(app)
    val authStore = AuthStore(app)
    val files = BookFileManager(app)
    val apiClient = ApiClient(authStore)
    val syncScheduler = SyncScheduler(app)

    val bookRepository = BookRepository(database.bookDao(), files, apiClient, authStore, syncScheduler)
    val bookmarkRepository = BookmarkRepository(database.bookmarkDao(), syncScheduler)
    val sessionRepository = SessionRepository(database.readingSessionDao(), syncScheduler)
    val accountRepository = AccountRepository(apiClient, authStore, syncScheduler)
    val syncRepository = SyncRepository(database, files, apiClient, authStore)
}
