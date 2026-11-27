package com.bookreader.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bookreader.app.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Account and synchronization state. Without a token the app works only locally. */
data class AuthSession(
    val serverUrl: String = BuildConfig.DEFAULT_SERVER_URL,
    val accessToken: String? = null,
    val expiresAt: Long? = null,
    val email: String? = null,
    val displayName: String? = null,
    /** serverTime from the last successful sync (sent back as lastSyncAt). */
    val lastSyncAt: Long? = null,
    /** Phone time of the last successful sync, for display. */
    val lastSyncLocalTime: Long? = null,
) {
    val isLoggedIn: Boolean
        get() = accessToken != null && (expiresAt == null || expiresAt > System.currentTimeMillis())
}

private val Context.authDataStore by preferencesDataStore(name = "auth")

class AuthStore(private val context: Context) {

    private object Keys {
        val SERVER_URL = stringPreferencesKey("server_url")
        val TOKEN = stringPreferencesKey("access_token")
        val EXPIRES_AT = longPreferencesKey("expires_at")
        val EMAIL = stringPreferencesKey("email")
        val NAME = stringPreferencesKey("display_name")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        val LAST_SYNC_LOCAL = longPreferencesKey("last_sync_local")
    }

    val session: Flow<AuthSession> = context.authDataStore.data.map { p ->
        AuthSession(
            serverUrl = p[Keys.SERVER_URL] ?: BuildConfig.DEFAULT_SERVER_URL,
            accessToken = p[Keys.TOKEN],
            expiresAt = p[Keys.EXPIRES_AT],
            email = p[Keys.EMAIL],
            displayName = p[Keys.NAME],
            lastSyncAt = p[Keys.LAST_SYNC_AT],
            lastSyncLocalTime = p[Keys.LAST_SYNC_LOCAL],
        )
    }

    suspend fun current(): AuthSession = session.first()

    suspend fun saveLogin(serverUrl: String, token: String, expiresAt: Long, email: String, displayName: String) {
        context.authDataStore.edit {
            it[Keys.SERVER_URL] = serverUrl
            it[Keys.TOKEN] = token
            it[Keys.EXPIRES_AT] = expiresAt
            it[Keys.EMAIL] = email
            it[Keys.NAME] = displayName
            // a different account must start from a full sync
            it.remove(Keys.LAST_SYNC_AT)
            it.remove(Keys.LAST_SYNC_LOCAL)
        }
    }

    suspend fun saveSync(serverTime: Long) {
        context.authDataStore.edit {
            it[Keys.LAST_SYNC_AT] = serverTime
            it[Keys.LAST_SYNC_LOCAL] = System.currentTimeMillis()
        }
    }

    suspend fun logout() {
        context.authDataStore.edit {
            it.remove(Keys.TOKEN)
            it.remove(Keys.EXPIRES_AT)
            it.remove(Keys.EMAIL)
            it.remove(Keys.NAME)
            it.remove(Keys.LAST_SYNC_AT)
            it.remove(Keys.LAST_SYNC_LOCAL)
        }
    }
}
