package com.awbp.bookwave.core.ui.reader

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderTopBar(
    title: String,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    bookmarkActions: @Composable () -> Unit,
) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад")
            }
        },
        actions = {
            bookmarkActions()
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Default.Settings, "Настройки чтения")
            }
        },
    )
}

@Composable
internal fun ReaderBottomBar(page: Int, pageCount: Int, onSeek: (Int) -> Unit) {
    var showPageDialog by rememberSaveable { mutableStateOf(false) }
    if (showPageDialog) {
        PageJumpDialog(pageCount, onDismiss = { showPageDialog = false }, onSeek = onSeek)
    }
    val last = pageCount - 1
    var drag by remember { mutableStateOf<Float?>(null) }
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (last > 0) {
                Slider(
                    value = drag ?: page.toFloat(),
                    onValueChange = { drag = it },
                    onValueChangeFinished = {
                        drag?.let { onSeek(it.roundToInt()) }
                        drag = null
                    },
                    valueRange = 0f..last.toFloat(),
                    modifier = Modifier.weight(1f),
                )
            }
            TextButton(onClick = { showPageDialog = true }) {
                Text("${(drag?.roundToInt() ?: page) + 1} / $pageCount")
            }
        }
    }
}
