package com.bookreader.app.data.repo

import com.bookreader.app.data.local.BookEntity
import com.bookreader.app.data.local.BookmarkDao
import com.bookreader.app.data.local.BookmarkEntity
import com.bookreader.app.data.local.BookmarkWithBook
import com.bookreader.app.sync.SyncScheduler
import kotlinx.coroutines.flow.Flow

class BookmarkRepository(private val dao: BookmarkDao, private val syncScheduler: SyncScheduler) {

    fun observeAll(): Flow<List<BookmarkWithBook>> = dao.observeAll()

    fun observeForBook(bookId: Long): Flow<List<BookmarkEntity>> = dao.observeForBook(bookId)

    suspend fun add(book: BookEntity, position: Int, snippet: String) {
        val now = System.currentTimeMillis()
        dao.insert(BookmarkEntity(bookId = book.id, bookFingerprint = book.fingerprint, position = position,
            snippet = snippet.take(SNIPPET_LENGTH), createdAt = now, updatedAt = now))
        syncScheduler.requestSync()
    }

    suspend fun delete(id: String) {
        dao.markDeleted(id, System.currentTimeMillis())
        syncScheduler.requestSync()
    }

    companion object {
        const val SNIPPET_LENGTH = 100
    }
}
