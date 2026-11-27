package com.bookreader.app.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookreader.app.data.local.BookEntity
import com.bookreader.app.data.local.BookmarkEntity
import com.bookreader.app.data.prefs.ReaderTheme
import com.bookreader.app.data.prefs.Settings
import com.bookreader.app.data.prefs.SettingsStore
import com.bookreader.app.data.repo.BookRepository
import com.bookreader.app.data.repo.BookmarkRepository
import com.bookreader.app.data.repo.SessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReaderUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val book: BookEntity? = null,
    val text: String = "",
    val pageStarts: List<Int> = listOf(0),
    val page: Int = 0,
    val position: Int = 0,
) {
    val pageCount: Int get() = pageStarts.size
    val pageText: String
        get() {
            if (text.isEmpty()) return ""
            val start = pageStarts.getOrElse(page) { 0 }
            val end = pageStarts.getOrElse(page + 1) { text.length }
            return text.substring(start, end).trimEnd()
        }
    val pageRange: IntRange
        get() = pageStarts.getOrElse(page) { 0 } until pageStarts.getOrElse(page + 1) { text.length }
    /** Share of the text up to the end of the current page, so the last page gives 100%. */
    val progress: Float
        get() = if (text.isEmpty()) 0f else pageStarts.getOrElse(page + 1) { text.length }.toFloat() / text.length
}

class ReaderViewModel(
    private val bookId: Long,
    startPosition: Int,
    private val books: BookRepository,
    private val bookmarks: BookmarkRepository,
    private val sessions: SessionRepository,
    private val settingsStore: SettingsStore,
    private val appScope: CoroutineScope,
) : ViewModel() {

    private val _state = MutableStateFlow(ReaderUiState())
    val state: StateFlow<ReaderUiState> = _state.asStateFlow()

    val settings: StateFlow<Settings> = settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    val bookBookmarks: StateFlow<List<BookmarkEntity>> = bookmarks.observeForBook(bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var charsPerPage = 0
    private var saveJob: Job? = null
    private val sessionStart = System.currentTimeMillis()
    private var sessionStartPage = -1
    private var maxPageReached = 0
    /** True after the user moved in the book; opening alone must not overwrite progress from another phone. */
    private var moved = false

    init {
        viewModelScope.launch {
            val book = books.getBook(bookId)
            if (book == null || book.isDeleted) {
                _state.update { it.copy(isLoading = false, error = "Книгу не знайдено") }
                return@launch
            }
            books.markOpened(bookId)
            val text = try {
                books.loadText(book)
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = "Не вдалося відкрити файл книги") }
                return@launch
            }
            if (startPosition >= 0) moved = true // opened from a bookmark
            val position = if (startPosition >= 0) startPosition else book.position
            _state.update { it.copy(isLoading = false, book = book, text = text, position = position.coerceIn(0, text.length)) }
            repaginate()
        }
    }

    /** Called by the screen when the text area size or the font size changes. */
    fun onLayout(charsPerPage: Int) {
        if (charsPerPage == this.charsPerPage) return
        this.charsPerPage = charsPerPage
        repaginate()
    }

    private fun repaginate() {
        val current = _state.value
        if (current.text.isEmpty() || charsPerPage <= 0) return
        viewModelScope.launch {
            val starts = withContext(Dispatchers.Default) { Paginator.paginate(current.text, charsPerPage) }
            val page = Paginator.pageOf(starts, _state.value.position)
            if (sessionStartPage < 0) sessionStartPage = page
            maxPageReached = maxOf(maxPageReached, page)
            _state.update { it.copy(pageStarts = starts, page = page) }
        }
    }

    fun nextPage() = goToPage(_state.value.page + 1)

    fun previousPage() = goToPage(_state.value.page - 1)

    fun goToPage(page: Int) {
        val s = _state.value
        val target = page.coerceIn(0, s.pageCount - 1)
        if (target == s.page && s.position == s.pageStarts[target]) return
        maxPageReached = maxOf(maxPageReached, target)
        moved = true
        _state.update { it.copy(page = target, position = it.pageStarts[target]) }
        scheduleSave()
    }

    fun goToPosition(position: Int) {
        val s = _state.value
        goToPage(Paginator.pageOf(s.pageStarts, position))
    }

    /** Writes the position at most once per second while the user is turning pages. */
    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(1_000)
            saveNow()
        }
    }

    private suspend fun saveNow() {
        val s = _state.value
        if (s.book == null) return
        books.saveProgress(bookId, s.position, s.progress)
    }

    fun isCurrentPageBookmarked(list: List<BookmarkEntity>): BookmarkEntity? {
        val range = _state.value.pageRange
        return list.firstOrNull { it.position in range }
    }

    fun toggleBookmark() {
        val s = _state.value
        val book = s.book ?: return
        viewModelScope.launch {
            val existing = isCurrentPageBookmarked(bookBookmarks.value)
            if (existing != null) {
                bookmarks.delete(existing.id)
            } else {
                val snippet = s.pageText.replace(Regex("\\s+"), " ").trim()
                bookmarks.add(book, s.pageStarts[s.page], snippet)
            }
        }
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch { bookmarks.delete(id) }
    }

    fun changeFontSize(delta: Int) {
        viewModelScope.launch { settingsStore.setFontSize(settings.value.fontSize + delta) }
    }

    fun setReaderTheme(theme: ReaderTheme) {
        viewModelScope.launch { settingsStore.setReaderTheme(theme) }
    }

    override fun onCleared() {
        // viewModelScope is already cancelled here, so the last writes go to the app-wide scope
        val s = _state.value
        val book = s.book ?: return
        val end = System.currentTimeMillis()
        val pages = (maxPageReached - sessionStartPage).coerceAtLeast(0)
        val save = moved
        appScope.launch {
            if (save) books.saveProgress(bookId, s.position, s.progress)
            sessions.record(book.fingerprint, sessionStart, end, pages)
        }
    }
}
