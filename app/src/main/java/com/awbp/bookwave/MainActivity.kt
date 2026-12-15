package com.awbp.bookwave

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.ViewTreeObserver
import androidx.fragment.app.FragmentActivity
import com.awbp.bookwave.screens.reader.ReaderRoute
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.awbp.bookwave.core.settings.ThemeMode
import com.awbp.bookwave.screens.home.HomeRoute
import com.awbp.bookwave.screens.settings.SettingsRoute
import com.awbp.bookwave.screens.settings.SettingsUiState
import com.awbp.bookwave.screens.settings.SettingsViewModel
import com.awbp.bookwave.screens.shelf.ShelfScreenRoute
import com.awbp.bookwave.ui.theme.BookWaveTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.serialization.Serializable

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppWrapper()
        }
    }
}

@Composable
private fun MainActivity.AppWrapper(
    settingsViewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val userSettings = when (val settings = state) {
        SettingsUiState.Loading -> {
            val view = LocalView.current
            DisposableEffect(view) {
                val listener = ViewTreeObserver.OnPreDrawListener { false }
                view.viewTreeObserver.addOnPreDrawListener(listener)
                onDispose { view.viewTreeObserver.removeOnPreDrawListener(listener) }
            }
            return
        }
        is SettingsUiState.Success -> settings.userSettings
    }
    val darkTheme = when (userSettings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    LaunchedEffect(darkTheme) {
        val barStyle = if (darkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
    }

    BookWaveTheme(darkTheme = darkTheme, dynamicColor = userSettings.isDynamicColor, isOledMode = userSettings.isOledMode) {
        App(darkTheme = darkTheme, settingsViewModel = settingsViewModel)
    }
}

sealed interface Route {
    @Serializable
    data object Home : Route

    @Serializable
    data object Shelf : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data class Reader(val bookId: String) : Route
}

@Composable
fun App(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
) {
    val openBook: (String) -> Unit = { bookId ->
        navController.navigate(Route.Reader(bookId)) { launchSingleTop = true }
    }
    NavHost(
        navController = navController,
        startDestination = Route.Home,
        modifier = modifier,
    ) {
        composable<Route.Home> {
            HomeRoute(onBookClick = openBook, onSettingsClick = {
                navController.navigate(Route.Settings) {
                    launchSingleTop = true
                }
            })
        }
        composable<Route.Shelf> {
            ShelfScreenRoute(onBookClick = openBook, onBackClick = { navController.popBackStack() })
        }
        composable<Route.Reader> {
            ReaderRoute(darkTheme = darkTheme, onBackClick = { navController.popBackStack() })
        }
        composable<Route.Settings> {
            SettingsRoute(
                onBackClick = { navController.popBackStack() },
                viewModel = settingsViewModel,
            )
        }
    }
}