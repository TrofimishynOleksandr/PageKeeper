package com.bookreader.app.ui.account

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookreader.app.BuildConfig
import com.bookreader.app.data.repo.AccountRepository
import com.bookreader.app.ui.common.appViewModel
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

private const val LOCAL_NETWORK_PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"

class LoginViewModel(private val account: AccountRepository) : ViewModel() {
    var registerMode by mutableStateOf(false)
    // The server address is set at build time (DEFAULT_SERVER_URL in app/build.gradle.kts), not by the user.
    private val serverUrl = BuildConfig.DEFAULT_SERVER_URL
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var name by mutableStateOf("")
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var done by mutableStateOf(false)
        private set

    fun submit() {
        error = when {
            email.isBlank() || password.isBlank() -> "Введіть email і пароль"
            registerMode && password.length < 8 -> "Пароль має містити щонайменше 8 символів"
            registerMode && name.isBlank() -> "Введіть ім'я"
            else -> null
        }
        if (error != null) return
        loading = true
        viewModelScope.launch {
            val result = if (registerMode) account.register(serverUrl, email, password, name)
            else account.login(serverUrl, email, password)
            loading = false
            if (result == null) done = true else error = result
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(onDone: () -> Unit) {
    val vm = appViewModel { LoginViewModel(it.accountRepository) }
    LaunchedEffect(vm.done) { if (vm.done) onDone() }

    // Android 17+ blocks connections to local addresses (the course server) without this runtime permission.
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.submit() }
    val submit = {
        if (Build.VERSION.SDK_INT >= 37 &&
            ContextCompat.checkSelfPermission(context, LOCAL_NETWORK_PERMISSION) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(LOCAL_NETWORK_PERMISSION)
        } else vm.submit()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Обліковий запис") },
                navigationIcon = {
                    IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад") }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            PrimaryTabRow(selectedTabIndex = if (vm.registerMode) 1 else 0) {
                Tab(selected = !vm.registerMode, onClick = { vm.registerMode = false }, text = { Text("Вхід") })
                Tab(selected = vm.registerMode, onClick = { vm.registerMode = true }, text = { Text("Реєстрація") })
            }
            Column(Modifier.padding(16.dp)) {
                if (vm.registerMode) {
                    OutlinedTextField(vm.name, { vm.name = it }, label = { Text("Ім'я") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(
                    vm.email, { vm.email = it }, label = { Text("Email") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                OutlinedTextField(
                    vm.password, { vm.password = it }, label = { Text("Пароль") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    supportingText = { if (vm.registerMode) Text("Щонайменше 8 символів") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                vm.error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp))
                }
                Button(onClick = submit, enabled = !vm.loading, modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
                    if (vm.loading) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.padding(2.dp))
                    else Text(if (vm.registerMode) "Зареєструватися" else "Увійти")
                }
                Text(
                    "Обліковий запис потрібен лише для синхронізації між пристроями та статистики. " +
                        "Без нього додаток повністю працює на телефоні.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }
}
