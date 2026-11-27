package com.bookreader.app.data.repo

import com.bookreader.app.data.prefs.AuthStore
import com.bookreader.app.data.remote.ApiClient
import com.bookreader.app.data.remote.AuthResponse
import com.bookreader.app.data.remote.LoginRequest
import com.bookreader.app.data.remote.RegisterRequest
import com.bookreader.app.data.remote.StatsResponse
import com.bookreader.app.sync.SyncScheduler
import java.time.Instant
import java.time.ZoneId

class AccountRepository(
    private val apiClient: ApiClient,
    private val authStore: AuthStore,
    private val syncScheduler: SyncScheduler,
) {

    val session = authStore.session

    /** Returns null on success or an error message. */
    suspend fun login(serverUrl: String, email: String, password: String): String? = authenticate(serverUrl) {
        apiClient.api(serverUrl).login(LoginRequest(email.trim(), password))
    }

    suspend fun register(serverUrl: String, email: String, password: String, name: String): String? =
        authenticate(serverUrl) {
            apiClient.api(serverUrl).register(RegisterRequest(email.trim(), password, name.trim()))
        }

    private suspend fun authenticate(serverUrl: String, call: suspend () -> AuthResponse): String? = try {
        val response = call()
        authStore.saveLogin(
            serverUrl = ApiClient.normalize(serverUrl),
            token = response.accessToken,
            expiresAt = runCatching { Instant.parse(response.expiresAt).toEpochMilli() }.getOrDefault(Long.MAX_VALUE),
            email = response.user.email,
            displayName = response.user.displayName,
        )
        syncScheduler.requestSync()
        null
    } catch (e: Exception) {
        apiClient.errorMessage(e)
    }

    suspend fun logout() = authStore.logout()

    suspend fun stats(days: Int): Result<StatsResponse> = try {
        Result.success(apiClient.api().stats(days, ZoneId.systemDefault().id))
    } catch (e: Exception) {
        Result.failure(Exception(apiClient.errorMessage(e)))
    }
}
