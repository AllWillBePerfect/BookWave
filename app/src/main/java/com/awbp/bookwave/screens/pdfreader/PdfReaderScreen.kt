package com.awbp.bookwave.screens.pdfreader

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.ui.theme.PreviewTheme

internal sealed interface PdfScreenState {
    data object Loading : PdfScreenState
    data object Unsupported : PdfScreenState
    data object Unavailable : PdfScreenState
    data class Ready(val title: String, val page: Int, val pageCount: Int) : PdfScreenState
}

@Composable
internal fun PdfReaderScreen(
    state: PdfScreenState,
    darkTheme: Boolean,
    onBackClick: () -> Unit,
    onSeek: (Int) -> Unit,
    pages: @Composable (modifier: Modifier, night: Boolean, onTap: () -> Unit) -> Unit,
) {
    var night by rememberSaveable { mutableStateOf(darkTheme) }
    var controls by rememberSaveable { mutableStateOf(true) }
    var settings by rememberSaveable { mutableStateOf(false) }

    Surface(Modifier.fillMaxSize()) {
        if (state !is PdfScreenState.Ready) {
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

        if (!controls) ImmersiveMode()
        Column(Modifier.fillMaxSize()) {
            if (controls) {
                ReaderTopBar(state.title, onBackClick, onSettingsClick = { settings = true })
            }
            pages(Modifier.weight(1f).fillMaxWidth(), night) { controls = !controls }
            if (controls) {
                ReaderBottomBar(state.page, state.pageCount, onSeek)
            }
        }
        ReaderSettingsSheet(
            settings = settings,
            night = night,
            onNightChange = { night = it },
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
        darkTheme = false,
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
