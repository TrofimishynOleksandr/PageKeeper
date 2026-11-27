package com.bookreader.app.data.remote

import com.bookreader.app.data.prefs.AuthStore
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Builds the Retrofit API for the server address saved in AuthStore and adds the Bearer token. */
class ApiClient(private val authStore: AuthStore) {

    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(Interceptor { chain ->
            val token = runBlocking { authStore.current().accessToken }
            val request = chain.request()
            val authorized = if (token != null && request.header("Authorization") == null &&
                !request.url.encodedPath.contains("/api/auth/")) {
                request.newBuilder().header("Authorization", "Bearer $token").build()
            } else request
            chain.proceed(authorized)
        })
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .build()

    private var cachedUrl: String? = null
    private var cachedApi: ApiService? = null

    @Synchronized
    fun api(baseUrl: String): ApiService {
        val url = normalize(baseUrl)
        cachedApi?.let { if (cachedUrl == url) return it }
        val api = Retrofit.Builder()
            .baseUrl(url)
            .client(httpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(ApiService::class.java)
        cachedUrl = url
        cachedApi = api
        return api
    }

    suspend fun api(): ApiService = api(authStore.current().serverUrl)

    /** Downloads a small file such as a cover image. */
    fun download(url: String): ByteArray {
        httpClient.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            return response.body?.bytes() ?: throw IOException("Empty body")
        }
    }

    /** Human-readable message for an exception thrown by the API. */
    fun errorMessage(e: Throwable): String = when (e) {
        is HttpException -> {
            val body = e.response()?.errorBody()?.string()
            val problem = body?.let { runCatching { json.decodeFromString(ProblemDetail.serializer(), it) }.getOrNull() }
            when {
                problem?.errors?.isNotEmpty() == true -> problem.errors.entries.joinToString("\n") { "${it.key}: ${it.value}" }
                problem?.detail != null -> problem.detail
                e.code() == 401 -> "Потрібно увійти знову"
                else -> "Помилка сервера (${e.code()})"
            }
        }
        is IOException -> "Немає з'єднання з сервером"
        else -> e.message ?: "Невідома помилка"
    }

    companion object {
        fun normalize(url: String): String {
            val trimmed = url.trim()
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "http://$trimmed"
            return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }
    }
}
