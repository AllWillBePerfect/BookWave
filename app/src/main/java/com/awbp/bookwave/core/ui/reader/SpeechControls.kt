package com.awbp.bookwave.core.ui.reader

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.awbp.bookwave.core.tts.SpeechBook
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awbp.bookwave.core.designsystem.component.BookWaveBottomSheet
import com.awbp.bookwave.core.tts.SpeechMode
import com.awbp.bookwave.core.tts.SpeechViewModel
import com.awbp.bookwave.core.tts.Voice

@Composable
internal fun spokenChunk(bookId: String?, viewModel: SpeechViewModel = hiltViewModel()): com.awbp.bookwave.core.tts.SpeechChunk? {
    val spoken by viewModel.spoken.collectAsStateWithLifecycle()
    return spoken?.takeIf { it.first == bookId }?.second
}

@Composable
internal fun SpeechControls(
    bookId: String,
    compact: Boolean = false,
    viewModel: SpeechViewModel = hiltViewModel(),
    source: suspend () -> SpeechBook,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var visible by rememberSaveable { mutableStateOf(false) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.stopAudio()
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            viewModel.stopAudio()
        }
    }
    val idle = state.mode == SpeechMode.Idle
    if (compact) {
        IconButton(onClick = { visible = true }) {
            Icon(Icons.Default.PlayArrow, "Чтение вслух",
                tint = if (idle) LocalContentColor.current else MaterialTheme.colorScheme.primary)
        }
    } else TextButton(onClick = { visible = true }) {
        Icon(Icons.Default.PlayArrow, null)
        Text(if (idle) "Слушать" else "Озвучка")
    }
    BookWaveBottomSheet(visible, onDismissRequest = { visible = false }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Чтение вслух", style = MaterialTheme.typography.titleLarge)
            state.book?.title?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            state.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (idle) {
                val saved by remember(bookId) { viewModel.position(bookId) }
                    .collectAsStateWithLifecycle(initialValue = null)
                saved?.let { position ->
                    Button(
                        onClick = { viewModel.read(position, source) },
                        enabled = state.selected != null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Продолжить прослушивание")
                    }
                    val place = position.page?.let { "Страница ${it + 1}" }
                        ?: position.locator?.title
                    if (!place.isNullOrBlank()) {
                        Text(place, style = MaterialTheme.typography.bodySmall)
                    }
                }
                OutlinedButton(onClick = { viewModel.read(source = source) }, enabled = state.selected != null,
                    modifier = Modifier.fillMaxWidth()) {
                    Text("Читать с текущего места")
                }
                Text("Голоса", style = MaterialTheme.typography.titleMedium)
                Text("Примеры доступны онлайн. После загрузки голоса книга озвучивается на устройстве.",
                    style = MaterialTheme.typography.bodySmall)
                Voice.entries.forEach { voice ->
                    val installed = voice in state.voices
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        if (installed) RadioButton(state.selected == voice, { viewModel.select(voice) })
                        Text(voice.label, Modifier.weight(1f))
                        TextButton(onClick = {
                            if (installed) {
                                viewModel.previewInstalled(voice)
                            } else viewModel.preview(voice)
                        }) { Text("Пример") }
                        if (installed) {
                            IconButton(onClick = { viewModel.delete(voice) }) {
                                Icon(Icons.Default.Delete, "Удалить голос ${voice.label}")
                            }
                        } else {
                            TextButton(onClick = { viewModel.install(voice) }) { Text("Скачать · 67 МБ") }
                        }
                    }
                }
            } else {
                val status = when (state.mode) {
                    SpeechMode.Download -> if (state.percent < 100) "Загрузка ${state.percent}%" else "Распаковка"
                    SpeechMode.Preview -> "Пример"
                    SpeechMode.Preparing -> "Подготовка"
                    SpeechMode.Playing -> "Чтение"
                    SpeechMode.Paused -> "Пауза"
                    SpeechMode.Removing -> "Удаление"
                    SpeechMode.Idle -> ""
                }
                Text("${state.active?.label} · $status")
                if (state.mode == SpeechMode.Playing || state.mode == SpeechMode.Paused) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = viewModel::previousSentence) { Text("Назад на фразу") }
                        TextButton(onClick = viewModel::nextSentence) { Text("Вперёд на фразу") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.mode == SpeechMode.Playing || state.mode == SpeechMode.Paused) {
                        Button(onClick = viewModel::pauseOrResume) {
                            Text(if (state.mode == SpeechMode.Paused) "Продолжить" else "Пауза")
                        }
                    }
                    if (state.mode != SpeechMode.Removing) {
                        OutlinedButton(onClick = viewModel::stop) {
                            Text(if (state.mode == SpeechMode.Download) "Отменить" else "Остановить")
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}