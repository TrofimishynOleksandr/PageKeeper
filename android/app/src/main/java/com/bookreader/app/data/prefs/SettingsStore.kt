package com.bookreader.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppTheme(val label: String) { SYSTEM("Системна"), LIGHT("Світла"), DARK("Темна") }

enum class ReaderTheme(val label: String) { LIGHT("Світла"), SEPIA("Сепія"), DARK("Темна") }

enum class SortOrder(val label: String) {
    LAST_OPENED("За останнім відкриттям"),
    TITLE("За назвою"),
    AUTHOR("За автором"),
    DATE_ADDED("За датою додавання"),
}

data class Settings(
    val appTheme: AppTheme = AppTheme.SYSTEM,
    val readerTheme: ReaderTheme = ReaderTheme.LIGHT,
    val fontSize: Int = DEFAULT_FONT_SIZE,
    val sortOrder: SortOrder = SortOrder.LAST_OPENED,
) {
    companion object {
        const val MIN_FONT_SIZE = 14
        const val MAX_FONT_SIZE = 28
        const val DEFAULT_FONT_SIZE = 18
    }
}

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val APP_THEME = stringPreferencesKey("app_theme")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val FONT_SIZE = intPreferencesKey("font_size")
        val SORT_ORDER = stringPreferencesKey("sort_order")
    }

    val settings: Flow<Settings> = context.settingsDataStore.data.map { p -> p.toSettings() }

    private fun Preferences.toSettings() = Settings(
        appTheme = enumOrDefault(this[Keys.APP_THEME], AppTheme.SYSTEM),
        readerTheme = enumOrDefault(this[Keys.READER_THEME], ReaderTheme.LIGHT),
        fontSize = (this[Keys.FONT_SIZE] ?: Settings.DEFAULT_FONT_SIZE)
            .coerceIn(Settings.MIN_FONT_SIZE, Settings.MAX_FONT_SIZE),
        sortOrder = enumOrDefault(this[Keys.SORT_ORDER], SortOrder.LAST_OPENED),
    )

    suspend fun setAppTheme(theme: AppTheme) = context.settingsDataStore.edit { it[Keys.APP_THEME] = theme.name }

    suspend fun setReaderTheme(theme: ReaderTheme) =
        context.settingsDataStore.edit { it[Keys.READER_THEME] = theme.name }

    suspend fun setFontSize(size: Int) = context.settingsDataStore.edit {
        it[Keys.FONT_SIZE] = size.coerceIn(Settings.MIN_FONT_SIZE, Settings.MAX_FONT_SIZE)
    }

    suspend fun setSortOrder(order: SortOrder) = context.settingsDataStore.edit { it[Keys.SORT_ORDER] = order.name }
}

private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
    name?.let { n -> enumValues<T>().firstOrNull { it.name == n } } ?: default
