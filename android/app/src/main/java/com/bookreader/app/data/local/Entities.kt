package com.bookreader.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/** Book in the library. Times are epoch milliseconds. */
@Entity(
    tableName = "books",
    indices = [Index(value = ["fingerprint"], unique = true), Index("last_opened_at")]
)
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** SHA-256 of the file content, lowercase hex. Identifies the book across devices. */
    val fingerprint: String,
    val title: String,
    val author: String?,
    /** "TXT" or "EPUB" */
    val format: String,
    @ColumnInfo(name = "file_path") val filePath: String,
    @ColumnInfo(name = "cover_path") val coverPath: String?,
    /** Character offset in the book text where the reader stopped. */
    val position: Int = 0,
    /** Read fraction 0..1 */
    val progress: Float = 0f,
    @ColumnInfo(name = "added_at") val addedAt: Long,
    @ColumnInfo(name = "last_opened_at") val lastOpenedAt: Long? = null,
    /** When the progress changed on this device; 0 = never (server version always wins). */
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "is_dirty") val isDirty: Boolean = true,
)

@Entity(
    tableName = "bookmarks",
    foreignKeys = [ForeignKey(
        entity = BookEntity::class,
        parentColumns = ["id"],
        childColumns = ["book_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("book_id")]
)
data class BookmarkEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "book_id") val bookId: Long,
    @ColumnInfo(name = "book_fingerprint") val bookFingerprint: String,
    val position: Int,
    val snippet: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "is_dirty") val isDirty: Boolean = true,
)

@Entity(tableName = "reading_sessions", indices = [Index("is_synced")])
data class ReadingSessionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "book_fingerprint") val bookFingerprint: String,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "duration_seconds") val durationSeconds: Int,
    @ColumnInfo(name = "pages_read") val pagesRead: Int,
    @ColumnInfo(name = "is_synced") val isSynced: Boolean = false,
)

/** Bookmark together with the book it belongs to (for the "Закладки" screen). */
data class BookmarkWithBook(
    @Embedded val bookmark: BookmarkEntity,
    @ColumnInfo(name = "book_title") val bookTitle: String,
    @ColumnInfo(name = "book_author") val bookAuthor: String?,
    @ColumnInfo(name = "book_cover") val bookCover: String?,
)
