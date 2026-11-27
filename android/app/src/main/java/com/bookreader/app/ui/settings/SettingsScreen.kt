package com.bookreader.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bookreader.app.BuildConfig
import com.bookreader.app.data.prefs.AppTheme
import com.bookreader.app.data.prefs.AuthSession
import com.bookreader.app.data.prefs.ReaderTheme
import com.bookreader.app.data.prefs.Settings
import com.bookreader.app.data.prefs.SettingsStore
import com.bookreader.app.data.repo.AccountRepository
import com.bookreader.app.sync.SyncScheduler
import com.bookreader.app.ui.common.appViewModel
import com.bookreader.app.ui.common.formatDateTime
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsStore: SettingsStore,
    private val account: AccountRepository,
    private val syncScheduler: SyncScheduler,
) : ViewModel() {
    val settings: StateFlow<Settings> = settingsStore.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())
    val session: StateFlow<AuthSession> = account.session.stateIn(viewModelScope, SharingStarted.Eagerly, AuthSession())
    val syncing: StateFlow<Boolean> = syncScheduler.isSyncing.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setAppTheme(t: AppTheme) = viewModelScope.launch { settingsStore.setAppTheme(t) }
    fun setReaderTheme(t: ReaderTheme) = viewModelScope.launch { settingsStore.setReaderTheme(t) }
    fun changeFont(delta: Int) = viewModelScope.launch { settingsStore.setFontSize(settings.value.fontSize + delta) }
    fun syncNow() = syncScheduler.syncNow()
    fun logout() = viewModelScope.launch { account.logout() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onLogin: () -> Unit, onStats: () -> Unit) {
    val vm = appViewModel { SettingsViewModel(it.settingsStore, it.accountRepository, it.syncScheduler) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val syncing by vm.syncing.collectAsStateWithLifecycle()
    var themeDialog by remember { mutableStateOf(false) }
    var aboutDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TopAppBar(title = { Text("Налаштування", fontWeight = FontWeight.Bold) }) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            SectionHeader("Оформлення")
            ListItem(
                headlineContent = { Text("Тема додатку") },
                supportingContent = { Text(settings.appTheme.label) },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                modifier = Modifier.clickable { themeDialog = true },
            )
            Text("Тема читання", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                ReaderTheme.entries.forEachIndexed { index, theme ->
                    SegmentedButton(
                        selected = settings.readerTheme == theme,
                        onClick = { vm.setReaderTheme(theme) },
                        shape = SegmentedButtonDefaults.itemShape(index, ReaderTheme.entries.size),
                    ) { Text(theme.label) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Розмір шрифту", modifier = Modifier.weight(1f))
                OutlinedButton(onClick = { vm.changeFont(-2) }, enabled = settings.fontSize > Settings.MIN_FONT_SIZE) { Text("A−") }
                Text("${settings.fontSize}", modifier = Modifier.padding(horizontal = 16.dp))
                OutlinedButton(onClick = { vm.changeFont(2) }, enabled = settings.fontSize < Settings.MAX_FONT_SIZE) { Text("A+") }
            }
            OutlinedCard(shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(
                    "Приклад тексту для попереднього перегляду розміру шрифту.",
                    fontFamily = FontFamily.Serif,
                    fontSize = settings.fontSize.sp,
                    lineHeight = (settings.fontSize * 1.45f).sp,
                    modifier = Modifier.padding(12.dp),
                )
            }

            HorizontalDivider(Modifier.padding(top = 20.dp))
            SectionHeader("Обліковий запис")
            if (session.isLoggedIn) {
                ListItem(
                    leadingContent = { Icon(Icons.Filled.AccountCircle, contentDescription = null) },
                    headlineContent = { Text(session.displayName ?: "") },
                    supportingContent = { Text(session.email ?: "") },
                )
                ListItem(
                    leadingContent = { Icon(Icons.Filled.Sync, contentDescription = null) },
                    headlineContent = { Text(if (syncing) "Синхронізація…" else "Синхронізувати зараз") },
                    supportingContent = {
                        Text(session.lastSyncLocalTime?.let { "Остання синхронізація: ${formatDateTime(it)}" }
                            ?: "Ще не синхронізовано")
                    },
                    modifier = Modifier.clickable(enabled = !syncing) { vm.syncNow() },
                )
                ListItem(
                    leadingContent = { Icon(Icons.Filled.BarChart, contentDescription = null) },
                    headlineContent = { Text("Статистика читання") },
                    trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onStats),
                )
                ListItem(
                    leadingContent = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                    headlineContent = { Text("Вийти") },
                    supportingContent = { Text("Книги та закладки на телефоні залишаться") },
                    modifier = Modifier.clickable { vm.logout() },
                )
            } else {
                ListItem(
                    leadingContent = { Icon(Icons.Filled.AccountCircle, contentDescription = null) },
                    headlineContent = { Text("Увійти або зареєструватися") },
                    supportingContent = { Text("Синхронізація прогресу між пристроями та статистика") },
                    trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onLogin),
                )
            }

            HorizontalDivider(Modifier.padding(top = 12.dp))
            SectionHeader("Інше")
            ListItem(
                headlineContent = { Text("Про додаток") },
                supportingContent = { Text("Версія ${BuildConfig.VERSION_NAME}") },
                modifier = Modifier.clickable { aboutDialog = true },
            )
        }
    }

    if (themeDialog) {
        AlertDialog(
            onDismissRequest = { themeDialog = false },
            title = { Text("Тема додатку") },
            text = {
                Column {
                    AppTheme.entries.forEach { theme ->
                        Row(
                            Modifier.fillMaxWidth().selectable(selected = theme == settings.appTheme,
                                onClick = { vm.setAppTheme(theme); themeDialog = false }).padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = theme == settings.appTheme, onClick = null)
                            Text(theme.label, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { themeDialog = false }) { Text("Закрити") } },
        )
    }
    if (aboutDialog) {
        AlertDialog(
            onDismissRequest = { aboutDialog = false },
            title = { Text("Читалка") },
            text = { Text("Додаток для читання книг TXT та EPUB.\nВерсія ${BuildConfig.VERSION_NAME}\n\nТВ-32 Трофімішин Олександр") },
            confirmButton = { TextButton(onClick = { aboutDialog = false }) { Text("OK") } },
        )
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}
