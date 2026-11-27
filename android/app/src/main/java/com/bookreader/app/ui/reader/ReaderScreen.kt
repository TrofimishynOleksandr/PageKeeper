package com.bookreader.app.ui.reader

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookreader.app.data.local.BookmarkEntity
import com.bookreader.app.data.prefs.ReaderTheme
import com.bookreader.app.data.prefs.Settings
import com.bookreader.app.ui.common.appViewModel
import com.bookreader.app.ui.common.formatDate
import com.bookreader.app.ui.theme.colors
import kotlin.math.floor

private const val SAMPLE = "Тут відображається текст книги, абзаци мають відступ першого рядка."

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(bookId: Long, startPosition: Int, onBack: () -> Unit) {
    val vm = appViewModel(key = "reader-$bookId-$startPosition") {
        ReaderViewModel(bookId, startPosition, it.bookRepository, it.bookmarkRepository, it.sessionRepository,
            it.settingsStore, it.appScope)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val bookmarks by vm.bookBookmarks.collectAsStateWithLifecycle()

    var panels by remember { mutableStateOf(false) }
    var showTextSheet by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    val colors = settings.readerTheme.colors()
    val currentBookmark = remember(state.page, state.pageStarts, bookmarks) { vm.isCurrentPageBookmarked(bookmarks) }

    // Status and navigation bar icons follow the reading theme (light icons on the dark page); restored on exit
    val view = LocalView.current
    DisposableEffect(colors.isDark) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val lightStatus = controller?.isAppearanceLightStatusBars
        val lightNavigation = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = !colors.isDark
        controller?.isAppearanceLightNavigationBars = !colors.isDark
        onDispose {
            lightStatus?.let { controller.isAppearanceLightStatusBars = it }
            lightNavigation?.let { controller.isAppearanceLightNavigationBars = it }
        }
    }

    Box(Modifier.fillMaxSize().background(colors.background)) {
        when {
            state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            state.error != null -> Text(state.error!!, color = colors.text, modifier = Modifier.align(Alignment.Center))
            else -> PageArea(
                text = state.pageText,
                settings = settings,
                textColor = colors.text,
                onLayout = vm::onLayout,
                onPrevious = vm::previousPage,
                onNext = vm::nextPage,
                onCenter = { panels = !panels },
            )
        }

        if (!panels && !state.isLoading && state.error == null) {
            Text(
                "${state.page + 1} / ${state.pageCount}",
                color = colors.text.copy(alpha = 0.5f),
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 10.dp),
            )
        }

        AnimatedVisibility(visible = panels, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopCenter)) {
            Surface(color = colors.panel, contentColor = colors.text, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад") }
                    Text(state.book?.title ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = vm::toggleBookmark) {
                        Icon(
                            if (currentBookmark != null) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Закладка",
                        )
                    }
                    IconButton(onClick = { showBookmarksSheet = true }) {
                        Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Закладки цієї книги")
                    }
                    TextButton(onClick = { showTextSheet = true }) {
                        Text("Аа", color = colors.text, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
            }
        }

        AnimatedVisibility(visible = panels, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) {
            Surface(color = colors.panel, contentColor = colors.text, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
                    var sliderValue by remember(state.page) { mutableFloatStateOf(state.page.toFloat()) }
                    if (state.pageCount > 1) {
                        Slider(
                            value = sliderValue,
                            onValueChange = { sliderValue = it },
                            onValueChangeFinished = { vm.goToPage(sliderValue.toInt()) },
                            valueRange = 0f..(state.pageCount - 1).toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = colors.text,
                                activeTrackColor = colors.text,
                                inactiveTrackColor = colors.text.copy(alpha = 0.25f),
                            ),
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Сторінка ${sliderValue.toInt() + 1} з ${state.pageCount}", style = MaterialTheme.typography.bodyMedium)
                        Text("${(state.progress * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }

    if (showTextSheet) {
        ModalBottomSheet(onDismissRequest = { showTextSheet = false }) {
            TextSettingsSheet(settings, onFontChange = vm::changeFontSize, onTheme = vm::setReaderTheme)
        }
    }
    if (showBookmarksSheet) {
        ModalBottomSheet(onDismissRequest = { showBookmarksSheet = false }) {
            BookBookmarksSheet(
                bookmarks = bookmarks,
                pageOf = { position -> Paginator.pageOf(state.pageStarts, position) + 1 },
                onOpen = { vm.goToPosition(it.position); showBookmarksSheet = false; panels = false },
                onDelete = { vm.deleteBookmark(it.id) },
            )
        }
    }
}

@Composable
private fun PageArea(
    text: String,
    settings: Settings,
    textColor: androidx.compose.ui.graphics.Color,
    onLayout: (Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onCenter: () -> Unit,
) {
    val style = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = settings.fontSize.sp,
        lineHeight = (settings.fontSize * 1.5f).sp,
        textAlign = TextAlign.Justify,
        color = textColor,
    )
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 32.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val third = size.width / 3f
                    when {
                        offset.x < third -> onPrevious()
                        offset.x > 2 * third -> onNext()
                        else -> onCenter()
                    }
                }
            }
            .pointerInput(Unit) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (total < -80f) onNext() else if (total > 80f) onPrevious()
                    },
                ) { _, dragAmount -> total += dragAmount }
            }
    ) {
        // Estimate how many characters fit on a page from the real width of a sample line
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val charsPerPage = remember(settings.fontSize, widthPx, heightPx) {
            val sample = measurer.measure(SAMPLE, style.copy(textAlign = TextAlign.Start))
            val charWidth = sample.size.width.toFloat() / SAMPLE.length
            val lineHeight = with(density) { (settings.fontSize * 1.5f).sp.toPx() }
            val columns = widthPx / charWidth
            val rows = floor(heightPx / lineHeight)
            (columns * rows * 0.8f).toInt()
        }
        LaunchedEffect(charsPerPage) { onLayout(charsPerPage) }

        // If an estimate is a bit too large, the rest of the page can still be scrolled, nothing is lost
        Text(
            text = text.split("\n").joinToString("\n") { if (it.isNotBlank()) " $it" else it },
            style = style,
            modifier = Modifier.fillMaxSize().verticalScroll(remember(text) { ScrollState(0) }),
        )
    }
}

@Composable
private fun TextSettingsSheet(settings: Settings, onFontChange: (Int) -> Unit, onTheme: (ReaderTheme) -> Unit) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
        Text("Вигляд тексту", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Розмір шрифту", modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { onFontChange(-2) }, enabled = settings.fontSize > Settings.MIN_FONT_SIZE) { Text("A−") }
            Text("${settings.fontSize}", modifier = Modifier.padding(horizontal = 16.dp))
            OutlinedButton(onClick = { onFontChange(2) }, enabled = settings.fontSize < Settings.MAX_FONT_SIZE) { Text("A+") }
        }
        Text("Тема читання", modifier = Modifier.padding(top = 20.dp, bottom = 12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            ReaderTheme.entries.forEach { theme ->
                val c = theme.colors()
                val selected = theme == settings.readerTheme
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(56.dp)
                            .border(if (selected) 3.dp else 1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .padding(4.dp)
                            .background(c.background, CircleShape)
                            .clickable { onTheme(theme) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Аа", color = c.text, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                    }
                    Text(theme.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun BookBookmarksSheet(
    bookmarks: List<BookmarkEntity>,
    pageOf: (Int) -> Int,
    onOpen: (BookmarkEntity) -> Unit,
    onDelete: (BookmarkEntity) -> Unit,
) {
    Column(Modifier.padding(bottom = 24.dp)) {
        Text("Закладки цієї книги · ${bookmarks.size}", style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        if (bookmarks.isEmpty()) {
            Text("Закладок ще немає. Натисніть на значок закладки вгорі, щоб зберегти сторінку.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp))
        }
        LazyColumn {
            items(bookmarks, key = { it.id }) { b ->
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(b) }.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Сторінка ${pageOf(b.position)}", fontWeight = FontWeight.Bold)
                        Text("«${b.snippet.take(80)}…»", maxLines = 2, overflow = TextOverflow.Ellipsis,
                            fontFamily = FontFamily.Serif, style = MaterialTheme.typography.bodyMedium)
                        Text(formatDate(b.createdAt), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDelete(b) }) { Icon(Icons.Filled.Delete, contentDescription = "Видалити") }
                }
            }
        }
    }
}
