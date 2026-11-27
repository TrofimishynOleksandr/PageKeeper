package com.bookreader.app.data.repo

import android.net.Uri
import com.bookreader.app.data.file.BookFileManager
import com.bookreader.app.data.file.UnsupportedBookException
import com.bookreader.app.data.local.BookDao
import com.bookreader.app.data.local.BookEntity
import com.bookreader.app.data.prefs.AuthStore
import com.bookreader.app.data.prefs.SortOrder
import com.bookreader.app.data.remote.ApiClient
import com.bookreader.app.sync.SyncScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class BookRepository(
    private val dao: BookDao,
    private val files: BookFileManager,
    private val apiClient: ApiClient,
    private val authStore: AuthStore,
    private val syncScheduler: SyncScheduler,
) {

    fun observeLibrary(query: String, sort: SortOrder): Flow<List<BookEntity>> =
        dao.observeBooks(query.trim()).map { books ->
            when (sort) {
                SortOrder.LAST_OPENED -> books.sortedWith(
                    compareByDescending<BookEntity> { it.lastOpenedAt ?: 0L }.thenByDescending { it.addedAt })
                SortOrder.TITLE -> books.sortedBy { it.title.lowercase() }
                SortOrder.AUTHOR -> books.sortedBy { (it.author ?: "￿").lowercase() }
                SortOrder.DATE_ADDED -> books.sortedByDescending { it.addedAt }
            }
        }

    fun observeLastOpened(): Flow<BookEntity?> = dao.observeLastOpened()

    fun observeBook(id: Long): Flow<BookEntity?> = dao.observeById(id)

    suspend fun getBook(id: Long): BookEntity? = dao.getById(id)

    /** Returns the imported book or throws with a message for the user. */
    suspend fun import(uri: Uri): BookEntity = withContext(Dispatchers.IO) {
        val imported = files.import(uri)
        val existing = dao.getByFingerprint(imported.fingerprint)
        if (existing != null && !existing.isDeleted) {
            throw UnsupportedBookException("Ця книга вже є в бібліотеці")
        }
        if (existing != null) dao.deleteRow(existing.id) // a deleted copy that has not been synced yet
        val book = BookEntity(
            fingerprint = imported.fingerprint,
            title = imported.title,
            author = imported.author,
            format = imported.format,
            filePath = imported.filePath,
            coverPath = imported.coverPath,
            addedAt = System.currentTimeMillis(),
            updatedAt = 0, // never changed here yet: the progress saved on the server wins
            isDirty = true,
        )
        val id = dao.insert(book)
        syncScheduler.requestSync()
        book.copy(id = id)
    }

    suspend fun delete(book: BookEntity) = withContext(Dispatchers.IO) {
        files.deleteFiles(book.filePath, book.coverPath)
        dao.markDeleted(book.id, System.currentTimeMillis())
        syncScheduler.requestSync()
    }

    suspend fun loadText(book: BookEntity): String = withContext(Dispatchers.IO) {
        files.loadText(book.filePath, book.format)
    }

    suspend fun saveProgress(id: Long, position: Int, progress: Float) {
        dao.updateProgress(id, position, progress.coerceIn(0f, 1f), System.currentTimeMillis())
    }

    suspend fun markOpened(id: Long) = dao.markOpened(id, System.currentTimeMillis())

    /** Looks the book up in Google Books through the server and stores the cover. Returns a message. */
    suspend fun findCover(book: BookEntity): String = withContext(Dispatchers.IO) {
        if (!authStore.current().isLoggedIn) return@withContext "Увійдіть в обліковий запис у Налаштуваннях"
        try {
            val meta = apiClient.api().metadata(book.title, book.author)
            val url = meta.coverUrl ?: return@withContext "Обкладинку не знайдено"
            val path = files.saveCover(book.fingerprint, apiClient.download(url))
            dao.updateCover(book.id, path)
            "Обкладинку додано"
        } catch (e: HttpException) {
            when (e.code()) {
                404 -> "Книгу не знайдено в Google Books"
                503 -> "Google Books зараз недоступний (можливо, вичерпано ліміт запитів). Спробуйте пізніше"
                else -> apiClient.errorMessage(e)
            }
        } catch (e: Exception) {
            apiClient.errorMessage(e)
        }
    }
}
