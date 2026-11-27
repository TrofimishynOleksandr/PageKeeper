package com.bookreader.app.data.repo

import com.bookreader.app.data.file.BookFileManager
import com.bookreader.app.data.local.AppDatabase
import com.bookreader.app.data.local.BookmarkEntity
import com.bookreader.app.data.prefs.AuthStore
import com.bookreader.app.data.remote.ApiClient
import com.bookreader.app.data.remote.BookSyncDto
import com.bookreader.app.data.remote.BookmarkSyncDto
import com.bookreader.app.data.remote.ReadingSessionDto
import com.bookreader.app.data.remote.SyncRequest
import com.bookreader.app.data.remote.SyncResponse
import retrofit2.HttpException

sealed interface SyncResult {
    data object Success : SyncResult
    data object NotLoggedIn : SyncResult
    data class Retry(val message: String) : SyncResult
    data class Failed(val message: String) : SyncResult
}

/**
 * One round of two-way synchronization (see section 5.3 of the coursework):
 * send dirty records and new reading sessions, apply what the server returns, then clean up.
 */
class SyncRepository(
    private val db: AppDatabase,
    private val files: BookFileManager,
    private val apiClient: ApiClient,
    private val authStore: AuthStore,
) {
    private val books = db.bookDao()
    private val bookmarks = db.bookmarkDao()
    private val sessions = db.readingSessionDao()

    suspend fun sync(): SyncResult {
        val session = authStore.current()
        if (!session.isLoggedIn) return SyncResult.NotLoggedIn

        val dirtyBooks = books.getDirty()
        val dirtyBookmarks = bookmarks.getDirty()
        val newSessions = sessions.getUnsynced()

        val request = SyncRequest(
            lastSyncAt = session.lastSyncAt,
            books = dirtyBooks.map {
                BookSyncDto(it.fingerprint, it.title.ifBlank { "Без назви" }.take(255), it.author?.take(255), it.format,
                    it.position, it.progress.toDouble(), it.updatedAt, it.isDeleted)
            },
            bookmarks = dirtyBookmarks.map {
                BookmarkSyncDto(it.id, it.bookFingerprint, it.position, it.snippet.take(500), it.createdAt, it.updatedAt, it.isDeleted)
            },
            sessions = newSessions.map {
                ReadingSessionDto(it.id, it.bookFingerprint, it.startedAt, it.durationSeconds, it.pagesRead)
            },
        )

        val response = try {
            apiClient.api(session.serverUrl).sync(request)
        } catch (e: HttpException) {
            if (e.code() == 401) {
                authStore.logout()
                return SyncResult.Failed("Сесія завершилась, увійдіть знову")
            }
            return if (e.code() >= 500) SyncResult.Retry(apiClient.errorMessage(e)) else SyncResult.Failed(apiClient.errorMessage(e))
        } catch (e: Exception) {
            return SyncResult.Retry(apiClient.errorMessage(e))
        }

        // what we sent is now on the server
        dirtyBooks.forEach { books.clearDirty(it.id, it.updatedAt) }
        dirtyBookmarks.forEach { bookmarks.clearDirty(it.id, it.updatedAt) }
        if (newSessions.isNotEmpty()) sessions.markSynced(newSessions.map { it.id })

        applyServerChanges(response)

        // deleted records the server already knows about can now be removed for good
        bookmarks.purgeDeleted()
        books.getPurgeable().forEach { books.deleteRow(it.id) }

        authStore.saveSync(response.serverTime)
        return SyncResult.Success
    }

    private suspend fun applyServerChanges(response: SyncResponse) {
        for (dto in response.books) {
            val local = books.getByFingerprint(dto.fingerprint) ?: continue // the book is not on this phone
            if (dto.updatedAt <= local.updatedAt) continue // the phone has the same or a newer version
            if (dto.deleted) {
                if (!local.isDeleted) files.deleteFiles(local.filePath, local.coverPath)
                books.update(local.copy(isDeleted = true, isDirty = false, updatedAt = dto.updatedAt))
            } else {
                books.update(local.copy(position = dto.position, progress = dto.progress.toFloat(),
                    updatedAt = dto.updatedAt, isDirty = false))
            }
        }
        for (dto in response.bookmarks) {
            val book = books.getByFingerprint(dto.bookFingerprint) ?: continue
            if (book.isDeleted) continue
            val existing = bookmarks.getById(dto.id)
            if (existing != null && dto.updatedAt <= existing.updatedAt) continue
            if (existing == null && dto.deleted) continue
            bookmarks.upsert(
                BookmarkEntity(id = dto.id, bookId = book.id, bookFingerprint = dto.bookFingerprint,
                    position = dto.position, snippet = dto.snippet ?: "", createdAt = dto.createdAt,
                    updatedAt = dto.updatedAt, isDeleted = dto.deleted, isDirty = false)
            )
        }
    }
}
