package com.bookreader.app.ui.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookreader.app.data.local.BookEntity
import com.bookreader.app.data.prefs.SortOrder
import com.bookreader.app.ui.common.BookCover
import com.bookreader.app.ui.common.appViewModel
import com.bookreader.app.ui.common.formatDate
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(onOpenBook: (Long) -> Unit) {
    val vm = appViewModel { LibraryViewModel(it.bookRepository, it.settingsStore) }
    val state by vm.state.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    var searching by remember { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }
    var sheetBook by remember { mutableStateOf<BookEntity?>(null) }
    var confirmDelete by remember { mutableStateOf<BookEntity?>(null) }
    val snackbar = remember { SnackbarHostState() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::import)
    }
    val openPicker = { picker.launch(arrayOf("text/plain", "application/epub+zip", "application/octet-stream")) }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.messageShown()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (searching) {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { searching = false; vm.onQueryChange("") }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                    },
                    title = {
                        TextField(
                            value = state.query,
                            onValueChange = vm::onQueryChange,
                            placeholder = { Text("Назва або автор") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions.Default,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    actions = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { vm.onQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Очистити")
                            }
                        }
                    },
                )
            } else {
                TopAppBar(
                    title = { Text("Бібліотека", fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = { searching = true }) {
                            Icon(Icons.Filled.Search, contentDescription = "Пошук")
                        }
                        Box {
                            IconButton(onClick = { sortMenu = true }) {
                                Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Сортування")
                            }
                            DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                                SortOrder.entries.forEach { order ->
                                    DropdownMenuItem(
                                        text = { Text(order.label) },
                                        leadingIcon = {
                                            if (order == state.sortOrder) Icon(Icons.Filled.Check, contentDescription = null)
                                            else Spacer(Modifier.size(24.dp))
                                        },
                                        onClick = { vm.onSortChange(order); sortMenu = false },
                                    )
                                }
                            }
                        }
                    },
                )
            }
        },
        floatingActionButton = {
            if (state.books.isNotEmpty()) {
                FloatingActionButton(onClick = openPicker) { Icon(Icons.Filled.Add, contentDescription = "Додати книгу") }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> Unit
                state.books.isEmpty() && state.query.isBlank() -> EmptyLibrary(onAdd = openPicker)
                state.books.isEmpty() -> Text(
                    "Нічого не знайдено",
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> LibraryGrid(
                    state = state,
                    onOpen = { onOpenBook(it.id) },
                    onLongPress = { sheetBook = it },
                )
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
        }
    }

    sheetBook?.let { book ->
        ModalBottomSheet(onDismissRequest = { sheetBook = null }) {
            BookSheet(
                book = book,
                onRead = { sheetBook = null; onOpenBook(book.id) },
                onFindCover = { sheetBook = null; vm.findCover(book) },
                onDelete = { sheetBook = null; confirmDelete = book },
            )
        }
    }

    confirmDelete?.let { book ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Видалити книгу?") },
            text = { Text("«${book.title}» буде видалено разом із закладками.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(book); confirmDelete = null }) { Text("Видалити") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Скасувати") } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryGrid(state: LibraryUiState, onOpen: (BookEntity) -> Unit, onLongPress: (BookEntity) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        state.continueReading?.let { book ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    SectionTitle("Продовжити читання")
                    ContinueCard(book, onClick = { onOpen(book) })
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionTitle("Усі книги · ${state.books.size}")
        }
        items(state.books, key = { it.id }) { book ->
            Column(
                Modifier.combinedClickable(onClick = { onOpen(book) }, onLongClick = { onLongPress(book) })
            ) {
                Box {
                    BookCover(book.coverPath, book.title, Modifier.fillMaxWidth().aspectRatio(2f / 3f))
                    // Visible way to open the book menu (read, find cover, delete); long press does the same
                    Surface(
                        onClick = { onLongPress(book) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Меню книги «${book.title}»",
                                modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Text(
                    book.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    book.author ?: "Невідомий автор",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                LinearProgressIndicator(
                    progress = { book.progress },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(4.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}

@Composable
private fun ContinueCard(book: BookEntity, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            BookCover(book.coverPath, book.title, Modifier.width(56.dp).height(84.dp), letterSize = 22.sp)
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(book.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    book.author ?: "Невідомий автор",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                    LinearProgressIndicator(progress = { book.progress }, modifier = Modifier.weight(1f).height(4.dp))
                    Text("${(book.progress * 100).toInt()}%", style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun EmptyLibrary(onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text("Бібліотека порожня", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp))
        Text(
            "Додайте першу книгу у форматі TXT або EPUB з пам'яті телефону",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        Button(onClick = onAdd, modifier = Modifier.padding(top = 24.dp)) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("Додати книгу", modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun BookSheet(book: BookEntity, onRead: () -> Unit, onFindCover: () -> Unit, onDelete: () -> Unit) {
    Column(Modifier.padding(bottom = 24.dp)) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            BookCover(book.coverPath, book.title, Modifier.width(52.dp).height(76.dp), letterSize = 20.sp)
            Column(Modifier.padding(start = 14.dp)) {
                Text(book.title, style = MaterialTheme.typography.titleMedium)
                Text(book.author ?: "Невідомий автор", color = MaterialTheme.colorScheme.onSurfaceVariant)
                val sizeMb = File(book.filePath).length() / 1024.0 / 1024.0
                Text(
                    "${book.format} · ${"%.1f".format(sizeMb)} МБ · додано ${formatDate(book.addedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text("Прочитано ${(book.progress * 100).toInt()}%", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        ListItem(
            headlineContent = { Text("Читати") },
            leadingContent = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null) },
            modifier = Modifier.clickable(onClick = onRead),
        )
        ListItem(
            headlineContent = { Text("Знайти обкладинку") },
            supportingContent = { Text("Google Books, потрібен вхід в обліковий запис") },
            leadingContent = { Icon(Icons.Filled.ImageSearch, contentDescription = null) },
            modifier = Modifier.clickable(onClick = onFindCover),
        )
        ListItem(
            headlineContent = { Text("Видалити з бібліотеки") },
            leadingContent = { Icon(Icons.Filled.Delete, contentDescription = null) },
            modifier = Modifier.clickable(onClick = onDelete),
        )
    }
}
