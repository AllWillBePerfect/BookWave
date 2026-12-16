package com.awbp.bookwave.screens.pdfreader

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.core.model.PageTheme
import com.awbp.bookwave.core.model.ReaderSettings
import com.awbp.bookwave.core.ui.reader.ReaderBottomBar
import com.awbp.bookwave.core.ui.reader.ReaderTopBar

internal sealed interface PdfScreenState {
    data object Loading : PdfScreenState
    data object Unsupported : PdfScreenState
    data object Unavailable : PdfScreenState
    data class Ready(val title: String, val page: Int, val pageCount: Int) : PdfScreenState
}

@Composable
internal fun PdfReaderScreen(
    state: PdfScreenState,
    bookmarks: BookmarksUiState,
    onBookmarkAction: (BookmarksUiAction) -> Unit,
    readerSettings: ReaderSettingsUiState,
    onSettingsAction: (ReaderSettingsUiAction) -> Unit,
    onBackClick: () -> Unit,
    onSeek: (Int) -> Unit,
    speech: @Composable () -> Unit = {},
    pages: @Composable (modifier: Modifier, theme: PageTheme, onTap: () -> Unit) -> Unit,
) {
    val preferences = readerSettings.preferences
    Surface(Modifier.fillMaxSize()) {
        if (state !is PdfScreenState.Ready || preferences == null) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                when (state) {
                    PdfScreenState.Unsupported -> Text("Для новой читалки нужен Android 9 или новее")
                    PdfScreenState.Unavailable -> Text("Не удалось открыть PDF")
                    else -> CircularProgressIndicator()
                }
                TextButton(onClick = onBackClick) { Text("Назад") }
            }
            return@Surface
        }

        var controls by rememberSaveable { mutableStateOf(!preferences.startFullscreen) }
        var settings by rememberSaveable { mutableStateOf(false) }
        var previewBrightness by remember { mutableStateOf<Float?>(null) }
        val theme = when (preferences.theme) {
            PageTheme.SYSTEM -> if (isSystemInDarkTheme()) PageTheme.DARK else PageTheme.LIGHT
            else -> preferences.theme
        }
        ReaderDisplay(previewBrightness ?: preferences.brightness, preferences.keepScreenOn)
        if (!controls) ImmersiveMode()
        Column(Modifier.fillMaxSize()) {
            if (controls) {
                ReaderTopBar(state.title, onBackClick, onSettingsClick = { settings = true }) {
                    BookmarkControls(state.page, state.pageCount, bookmarks, onBookmarkAction, onSeek)
                }
                if (bookmarks.writeFailed || bookmarks.loadFailed) {
                    Text(
                        if (bookmarks.loadFailed) "Не удалось загрузить закладки" else "Не удалось сохранить закладку",
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            pages(Modifier.weight(1f).fillMaxWidth(), theme) { controls = !controls }
            if (controls) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    speech()
                    Box(Modifier.weight(1f)) { ReaderBottomBar(state.page, state.pageCount, onSeek) }
                }
            }
        }
        ReaderSettingsSheet(
            settings = settings,
            preferences = preferences,
            writeFailed = readerSettings.writeFailed,
            onAction = onSettingsAction,
            onBrightnessPreview = { previewBrightness = it },
            onDismiss = { settings = false },
            onHideControls = {
                settings = false
                controls = false
            },
        )
    }
}

@PreviewLightDark
@Composable
private fun Preview() = PreviewTheme {
    PdfReaderScreen(
        state = PdfScreenState.Ready("Дюна", page = 41, pageCount = 349),
        bookmarks = BookmarksUiState(loading = false),
        onBookmarkAction = {},
        readerSettings = ReaderSettingsUiState(ReaderSettings()),
        onSettingsAction = {},
        onBackClick = {},
        onSeek = {},
    ) { modifier, _, _ ->
        Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.padding(28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Глава первая", style = MaterialTheme.typography.headlineSmall)
                Text("Вечером над пустыней поднялся ветер. На горизонте медленно гас свет.",
                    style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
