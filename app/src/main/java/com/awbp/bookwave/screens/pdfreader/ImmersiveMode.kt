package com.awbp.bookwave.screens.pdfreader

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

@Composable
internal fun ReaderDisplay(brightness: Float?, keepScreenOn: Boolean) {
    val view = LocalView.current
    val window = LocalContext.current.activity()?.window ?: return
    val originalBrightness = remember(window) { window.attributes.screenBrightness }
    val originalKeepOn = remember(view) { view.keepScreenOn }
    SideEffect {
        val target = brightness ?: originalBrightness
        if (window.attributes.screenBrightness != target) {
            window.attributes = window.attributes.apply { screenBrightness = target }
        }
        view.keepScreenOn = originalKeepOn || keepScreenOn
    }
    DisposableEffect(window, view) {
        onDispose {
            window.attributes = window.attributes.apply { screenBrightness = originalBrightness }
            view.keepScreenOn = originalKeepOn
        }
    }
}

@Composable
internal fun ImmersiveMode() {
    val view = LocalView.current
    val window = LocalContext.current.activity()?.window ?: return
    DisposableEffect(window, view) {
        val bars = WindowCompat.getInsetsController(window, view)
        val previous = bars.systemBarsBehavior
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            bars.show(WindowInsetsCompat.Type.systemBars())
            bars.systemBarsBehavior = previous
        }
    }
}
