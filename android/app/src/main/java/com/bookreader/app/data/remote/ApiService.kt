package com.bookreader.app.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface ApiService {
    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("api/users/me")
    suspend fun me(): UserDto

    @POST("api/sync")
    suspend fun sync(@Body body: SyncRequest): SyncResponse

    @GET("api/stats")
    suspend fun stats(@Query("days") days: Int, @Query("timezone") timezone: String): StatsResponse

    @GET("api/books/metadata")
    suspend fun metadata(@Query("title") title: String, @Query("author") author: String?): BookMetadata
}
