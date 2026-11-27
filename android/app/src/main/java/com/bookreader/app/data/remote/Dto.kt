package com.bookreader.app.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequest(val email: String, val password: String, val displayName: String)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class UserDto(val id: String, val email: String, val displayName: String, val createdAt: String? = null)

/** expiresAt is an ISO-8601 instant, e.g. 2026-12-26T15:17:48.081Z */
@Serializable
data class AuthResponse(val accessToken: String, val tokenType: String, val expiresAt: String, val user: UserDto)

@Serializable
data class BookSyncDto(
    val fingerprint: String,
    val title: String,
    val author: String? = null,
    val format: String,
    val position: Int,
    val progress: Double,
    val updatedAt: Long,
    val deleted: Boolean,
)

@Serializable
data class BookmarkSyncDto(
    val id: String,
    val bookFingerprint: String,
    val position: Int,
    val snippet: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deleted: Boolean,
)

@Serializable
data class ReadingSessionDto(
    val id: String,
    val bookFingerprint: String,
    val startedAt: Long,
    val durationSeconds: Int,
    val pagesRead: Int,
)

@Serializable
data class SyncRequest(
    val lastSyncAt: Long?,
    val books: List<BookSyncDto>,
    val bookmarks: List<BookmarkSyncDto>,
    val sessions: List<ReadingSessionDto>,
)

@Serializable
data class SyncResponse(
    val serverTime: Long,
    val books: List<BookSyncDto> = emptyList(),
    val bookmarks: List<BookmarkSyncDto> = emptyList(),
)

@Serializable
data class DailyStat(val date: String, val minutes: Long, val pagesRead: Int)

@Serializable
data class StatsResponse(
    val periodDays: Int,
    val totalMinutes: Long,
    val sessionsCount: Int,
    val pagesRead: Int,
    val currentStreakDays: Int,
    val booksInProgress: Long,
    val booksFinished: Long,
    val daily: List<DailyStat> = emptyList(),
)

@Serializable
data class BookMetadata(
    val title: String? = null,
    val authors: List<String> = emptyList(),
    val description: String? = null,
    val publishedDate: String? = null,
    val pageCount: Int? = null,
    val language: String? = null,
    val coverUrl: String? = null,
)

/** RFC 7807 error body returned by the server. */
@Serializable
data class ProblemDetail(
    val status: Int? = null,
    val title: String? = null,
    val detail: String? = null,
    val errors: Map<String, String> = emptyMap(),
)
