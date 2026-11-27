package com.bookreader.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bookreader.app.ui.account.LoginScreen
import com.bookreader.app.ui.account.StatsScreen
import com.bookreader.app.ui.bookmarks.BookmarksScreen
import com.bookreader.app.ui.library.LibraryScreen
import com.bookreader.app.ui.reader.ReaderScreen
import com.bookreader.app.ui.settings.SettingsScreen

object Routes {
    const val LIBRARY = "library"
    const val BOOKMARKS = "bookmarks"
    const val SETTINGS = "settings"
    const val LOGIN = "login"
    const val STATS = "stats"
    const val READER = "reader/{bookId}?position={position}"

    fun reader(bookId: Long, position: Int = -1) = "reader/$bookId?position=$position"
}

private data class TopLevel(val route: String, val label: String, val icon: ImageVector)

private val topLevel = listOf(
    TopLevel(Routes.LIBRARY, "Бібліотека", Icons.AutoMirrored.Filled.MenuBook),
    TopLevel(Routes.BOOKMARKS, "Закладки", Icons.Filled.Bookmarks),
    TopLevel(Routes.SETTINGS, "Налаштування", Icons.Filled.Settings),
)

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = topLevel.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    topLevel.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = { nav.navigateTopLevel(item.route) },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.LIBRARY,
            // screens with a bottom bar get its padding; the reader draws edge to edge itself
            modifier = if (showBottomBar) Modifier.padding(bottom = padding.calculateBottomPadding()) else Modifier,
        ) {
            composable(Routes.LIBRARY) {
                LibraryScreen(onOpenBook = { id -> nav.navigate(Routes.reader(id)) })
            }
            composable(Routes.BOOKMARKS) {
                BookmarksScreen(onOpen = { bookId, position -> nav.navigate(Routes.reader(bookId, position)) })
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onLogin = { nav.navigate(Routes.LOGIN) },
                    onStats = { nav.navigate(Routes.STATS) },
                )
            }
            composable(Routes.LOGIN) { LoginScreen(onDone = { nav.popBackStack() }) }
            composable(Routes.STATS) { StatsScreen(onBack = { nav.popBackStack() }) }
            composable(
                Routes.READER,
                arguments = listOf(
                    navArgument("bookId") { type = NavType.LongType },
                    navArgument("position") { type = NavType.IntType; defaultValue = -1 },
                ),
            ) { entry ->
                val bookId = entry.arguments?.getLong("bookId") ?: 0L
                val position = entry.arguments?.getInt("position") ?: -1
                ReaderScreen(bookId = bookId, startPosition = position, onBack = { nav.popBackStack() })
            }
        }
    }
}

private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
