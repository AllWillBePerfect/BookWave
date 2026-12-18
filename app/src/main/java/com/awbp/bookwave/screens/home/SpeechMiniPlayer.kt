package com.awbp.bookwave.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.FileType
import com.awbp.bookwave.core.tts.SpeechMode
import com.awbp.bookwave.core.ui.book.BookCover
import com.awbp.bookwave.core.ui.book.background
import com.awbp.bookwave.core.ui.book.foreground

@Composable
internal fun SpeechMiniPlayer(
    state: MiniPlayerState,
    cover: Painter?,
    onOpenBook: (Book) -> Unit,
    onToggle: () -> Unit,
    onStop: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val preparing = state.mode == SpeechMode.Preparing
    val paused = state.mode == SpeechMode.Paused
    val status = when {
        preparing -> R.string.mini_preparing
        paused -> R.string.mini_paused
        else -> R.string.mini_playing
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.large,
        color = colors.secondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val openLabel = stringResource(R.string.mini_open)
            Row(
                Modifier.weight(1f)
                    .then(if (state.book != null) Modifier.clickable(onClickLabel = openLabel) {
                        onOpenBook(state.book)
                    } else Modifier)
                    .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val jacket = Modifier.size(36.dp, 50.dp)
                if (cover != null) {
                    BookCover(state.title, cover, state.fileType, jacket)
                } else {
                    Box(jacket.background(state.fileType.background, MaterialTheme.shapes.extraSmall),
                        contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.icon_book), null, tint = state.fileType.foreground)
                    }
                }
                Column {
                    Text(state.title, style = MaterialTheme.typography.titleSmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(status, state.voice), style = MaterialTheme.typography.bodySmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (preparing) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            } else {
                FilledIconButton(onClick = onToggle) {
                    if (paused) {
                        Icon(Icons.Default.PlayArrow, stringResource(R.string.mini_resume))
                    } else {
                        val label = stringResource(R.string.mini_pause)
                        val tint = LocalContentColor.current
                        Canvas(Modifier.size(24.dp).semantics { contentDescription = label }) {
                            val bar = Size(4.dp.toPx(), 14.dp.toPx())
                            drawRect(tint, Offset(6.dp.toPx(), 5.dp.toPx()), bar)
                            drawRect(tint, Offset(14.dp.toPx(), 5.dp.toPx()), bar)
                        }
                    }
                }
            }
            IconButton(onClick = onStop) {
                Icon(Icons.Default.Close, stringResource(R.string.mini_stop))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun MiniPlayerPreview() = PreviewTheme {
    Column {
        for (mode in listOf(SpeechMode.Playing, SpeechMode.Paused, SpeechMode.Preparing)) {
            SpeechMiniPlayer(
                state = MiniPlayerState("id", "Путешествие к центру Земли", FileType.EPUB, "Ирина", mode),
                cover = null, onOpenBook = {}, onToggle = {}, onStop = {},
            )
        }
    }
}