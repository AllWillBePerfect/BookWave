package com.awbp.bookwave

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.ViewTreeObserver
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awbp.bookwave.core.designsystem.theme.BookWaveTheme
import com.awbp.bookwave.core.ui.book.LocalUseDocumentCovers
import dagger.hilt.android.AndroidEntryPoint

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
    viewModel: AppViewModel = hiltViewModel(),
) {
    val settings by viewModel.uiState.collectAsStateWithLifecycle()
    val userSettings = settings
    if (userSettings == null) {
        val view = LocalView.current
        DisposableEffect(view) {
            val listener = ViewTreeObserver.OnPreDrawListener { false }
            view.viewTreeObserver.addOnPreDrawListener(listener)
            onDispose { view.viewTreeObserver.removeOnPreDrawListener(listener) }
        }
        return
    }
    val darkTheme = userSettings.themeMode.isDark(isSystemInDarkTheme())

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

    BookWaveTheme(
        darkTheme = darkTheme,
        dynamicColor = userSettings.isDynamicColor,
        isOledMode = userSettings.isOledMode,
    ) {
        CompositionLocalProvider(LocalUseDocumentCovers provides userSettings.useDocumentCovers) {
            BookWaveNavHost(darkTheme = darkTheme)
        }
    }
}
