package com.bookreader.app.ui.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookreader.app.data.local.BookEntity
import com.bookreader.app.data.prefs.SettingsStore
import com.bookreader.app.data.prefs.SortOrder
import com.bookreader.app.data.repo.BookRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryUiState(
    val isLoading: Boolean = true,
    val books: List<BookEntity> = emptyList(),
    val continueReading: BookEntity? = null,
    val query: String = "",
    val sortOrder: SortOrder = SortOrder.LAST_OPENED,
)

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(
    private val books: BookRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val sortOrder = settingsStore.settings.map { it.sortOrder }

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    val state: StateFlow<LibraryUiState> = combine(query, sortOrder) { q, s -> q to s }
        .flatMapLatest { (q, s) ->
            combine(books.observeLibrary(q, s), books.observeLastOpened()) { list, last ->
                LibraryUiState(
                    isLoading = false,
                    books = list,
                    continueReading = if (q.isBlank()) last else null,
                    query = q,
                    sortOrder = s,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onSortChange(order: SortOrder) {
        viewModelScope.launch { settingsStore.setSortOrder(order) }
    }

    fun import(uri: Uri) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val book = books.import(uri)
                _message.value = "Додано: ${book.title}"
            } catch (e: Exception) {
                _message.value = e.message ?: "Не вдалося додати книгу"
            } finally {
                _busy.value = false
            }
        }
    }

    fun delete(book: BookEntity) {
        viewModelScope.launch {
            books.delete(book)
            _message.value = "Книгу видалено"
        }
    }

    fun findCover(book: BookEntity) {
        viewModelScope.launch {
            _busy.value = true
            _message.value = books.findCover(book)
            _busy.value = false
        }
    }

    fun messageShown() {
        _message.value = null
    }
}
