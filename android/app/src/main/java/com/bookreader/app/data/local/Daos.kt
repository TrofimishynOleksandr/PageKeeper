package com.bookreader.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query(
        """SELECT * FROM books
           WHERE is_deleted = 0
             AND (:query = '' OR title LIKE '%' || :query || '%' OR author LIKE '%' || :query || '%')"""
    )
    fun observeBooks(query: String): Flow<List<BookEntity>>

    @Query(
        """SELECT * FROM books WHERE is_deleted = 0 AND last_opened_at IS NOT NULL
           ORDER BY last_opened_at DESC LIMIT 1"""
    )
    fun observeLastOpened(): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getById(id: Long): BookEntity?

    @Query("SELECT * FROM books WHERE id = :id")
    fun observeById(id: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE fingerprint = :fingerprint")
    suspend fun getByFingerprint(fingerprint: String): BookEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(book: BookEntity): Long

    @Update
    suspend fun update(book: BookEntity)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteRow(id: Long)

    @Query(
        """UPDATE books SET position = :position, progress = :progress,
           updated_at = :now, is_dirty = 1 WHERE id = :id"""
    )
    suspend fun updateProgress(id: Long, position: Int, progress: Float, now: Long)

    @Query("UPDATE books SET last_opened_at = :now WHERE id = :id")
    suspend fun markOpened(id: Long, now: Long)

    @Query("UPDATE books SET cover_path = :path WHERE id = :id")
    suspend fun updateCover(id: Long, path: String)

    @Query("UPDATE books SET is_deleted = 1, is_dirty = 1, updated_at = :now WHERE id = :id")
    suspend fun markDeleted(id: Long, now: Long)

    @Query("SELECT * FROM books WHERE is_dirty = 1")
    suspend fun getDirty(): List<BookEntity>

    /** Clears the flag only if the record was not changed again while the sync was running. */
    @Query("UPDATE books SET is_dirty = 0 WHERE id = :id AND updated_at = :updatedAt")
    suspend fun clearDirty(id: Long, updatedAt: Long)

    @Query("SELECT * FROM books WHERE is_deleted = 1 AND is_dirty = 0")
    suspend fun getPurgeable(): List<BookEntity>
}

@Dao
interface BookmarkDao {
    @Query(
        """SELECT b.*, k.title AS book_title, k.author AS book_author, k.cover_path AS book_cover
           FROM bookmarks b JOIN books k ON k.id = b.book_id
           WHERE b.is_deleted = 0 AND k.is_deleted = 0
           ORDER BY b.created_at DESC"""
    )
    fun observeAll(): Flow<List<BookmarkWithBook>>

    @Query("SELECT * FROM bookmarks WHERE book_id = :bookId AND is_deleted = 0 ORDER BY position")
    fun observeForBook(bookId: Long): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE id = :id")
    suspend fun getById(id: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(bookmark: BookmarkEntity)

    @Upsert
    suspend fun upsert(bookmark: BookmarkEntity)

    @Query("UPDATE bookmarks SET is_deleted = 1, is_dirty = 1, updated_at = :now WHERE id = :id")
    suspend fun markDeleted(id: String, now: Long)

    @Query("SELECT * FROM bookmarks WHERE is_dirty = 1")
    suspend fun getDirty(): List<BookmarkEntity>

    @Query("UPDATE bookmarks SET is_dirty = 0 WHERE id = :id AND updated_at = :updatedAt")
    suspend fun clearDirty(id: String, updatedAt: Long)

    @Query("DELETE FROM bookmarks WHERE is_deleted = 1 AND is_dirty = 0")
    suspend fun purgeDeleted()
}

@Dao
interface ReadingSessionDao {
    @Insert
    suspend fun insert(session: ReadingSessionEntity)

    @Query("SELECT * FROM reading_sessions WHERE is_synced = 0")
    suspend fun getUnsynced(): List<ReadingSessionEntity>

    @Query("UPDATE reading_sessions SET is_synced = 1 WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>)
}
