package com.bookreader.app.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookreader.app.data.remote.StatsResponse
import com.bookreader.app.data.repo.AccountRepository
import com.bookreader.app.ui.common.appViewModel
import kotlinx.coroutines.launch

class StatsViewModel(private val account: AccountRepository) : ViewModel() {
    var days by mutableStateOf(7)
        private set
    var stats by mutableStateOf<StatsResponse?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(false)
        private set

    init {
        load(7)
    }

    fun load(period: Int) {
        days = period
        loading = true
        error = null
        viewModelScope.launch {
            account.stats(period)
                .onSuccess { stats = it }
                .onFailure { error = it.message }
            loading = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(onBack: () -> Unit) {
    val vm = appViewModel { StatsViewModel(it.accountRepository) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Статистика читання") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад") }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = vm.days == 7, onClick = { vm.load(7) }, label = { Text("Тиждень") })
                FilterChip(selected = vm.days == 30, onClick = { vm.load(30) }, label = { Text("Місяць") })
            }
            val stats = vm.stats
            when {
                vm.loading && stats == null -> Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                vm.error != null -> Column(Modifier.padding(top = 24.dp)) {
                    Text(vm.error!!, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { vm.load(vm.days) }) { Text("Спробувати ще") }
                }
                stats != null -> StatsContent(stats)
            }
            Text(
                "Статистика рахується на сервері з сесій читання, які надсилаються під час синхронізації.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp),
            )
        }
    }
}

@Composable
private fun StatsContent(stats: StatsResponse) {
    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Хвилин читання", stats.totalMinutes.toString(), Modifier.weight(1f))
            StatCard("Днів поспіль", stats.currentStreakDays.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Сторінок", stats.pagesRead.toString(), Modifier.weight(1f))
            StatCard("Сесій", stats.sessionsCount.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Читаю зараз", stats.booksInProgress.toString(), Modifier.weight(1f))
            StatCard("Прочитано книг", stats.booksFinished.toString(), Modifier.weight(1f))
        }
        Text("Хвилини по днях", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
        DailyChart(stats)
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(value, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DailyChart(stats: StatsResponse) {
    val max = (stats.daily.maxOfOrNull { it.minutes } ?: 0L).coerceAtLeast(1L)
    val showLabels = stats.daily.size <= 7
    Row(
        Modifier.fillMaxWidth().height(160.dp),
        horizontalArrangement = Arrangement.spacedBy(if (showLabels) 8.dp else 2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        stats.daily.forEach { day ->
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (showLabels && day.minutes > 0) Text("${day.minutes}", fontSize = 11.sp)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(fraction = (day.minutes.toFloat() / max).coerceAtLeast(0.02f) * 0.8f)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                )
                if (showLabels) Text(day.date.takeLast(5).replace('-', '.').let { "${it.substring(3)}.${it.substring(0, 2)}" },
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
