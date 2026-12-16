package com.awbp.bookwave.screens.pdfreader

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.core.designsystem.component.BookWaveBottomSheet
import com.awbp.bookwave.core.model.PageTheme
import com.awbp.bookwave.core.model.ReaderSettings
import com.awbp.bookwave.core.model.ReadingMode
import kotlin.math.roundToInt

@Composable
internal fun ReaderSettingsSheet(
    settings: Boolean,
    preferences: ReaderSettings,
    writeFailed: Boolean,
    onAction: (ReaderSettingsUiAction) -> Unit,
    onBrightnessPreview: (Float?) -> Unit,
    onDismiss: () -> Unit,
    onHideControls: () -> Unit,
) {
    BookWaveBottomSheet(visible = settings, onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text("Настройки чтения", style = MaterialTheme.typography.titleLarge)
            Text("Режим чтения", Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReadingMode.entries.forEach { mode ->
                    FilterChip(
                        selected = preferences.readingMode == mode,
                        onClick = { onAction(ReaderSettingsUiAction.SetReadingMode(mode)) },
                        label = {
                            Text(when (mode) {
                                ReadingMode.VERTICAL -> "Вертикально"
                                ReadingMode.HORIZONTAL -> "Горизонтально"
                                ReadingMode.SPREAD -> "Развороты"
                            })
                        },
                    )
                }
            }
            var spacing by remember { mutableStateOf<Float?>(null) }
            val gap = spacing ?: preferences.pageSpacingDp.toFloat()
            Text("Между страницами · ${gap.roundToInt()} dp", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = gap,
                valueRange = 0f..32f,
                steps = 7,
                onValueChange = { spacing = it },
                onValueChangeFinished = {
                    val value = gap.roundToInt()
                    onAction(ReaderSettingsUiAction.SetSpacing(value))
                    spacing = null
                },
            )
            Text("Тема страниц", Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PageTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = preferences.theme == theme,
                        onClick = { onAction(ReaderSettingsUiAction.SetTheme(theme)) },
                        label = {
                            Text(when (theme) {
                                PageTheme.SYSTEM -> "Системная"
                                PageTheme.LIGHT -> "Светлая"
                                PageTheme.DARK -> "Тёмная"
                                PageTheme.SEPIA -> "Сепия"
                                PageTheme.OLED -> "OLED"
                            })
                        },
                    )
                }
            }
            Text("Фильтр меняет цвета текста и изображений в PDF.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            ReaderSwitch("Системная яркость", preferences.brightness == null) { system ->
                onAction(ReaderSettingsUiAction.SetBrightness(if (system) null else 0.5f))
            }
            preferences.brightness?.let { brightness ->
                var drag by remember { mutableStateOf<Float?>(null) }
                DisposableEffect(Unit) { onDispose { onBrightnessPreview(null) } }
                Text("Яркость ${((drag ?: brightness) * 100).roundToInt()} %")
                Slider(
                    value = drag ?: brightness,
                    valueRange = 0.01f..1f,
                    onValueChange = { value ->
                        drag = value
                        onBrightnessPreview(value)
                    },
                    onValueChangeFinished = {
                        drag?.let { value -> onAction(ReaderSettingsUiAction.SetBrightness(value)) }
                        drag = null
                        onBrightnessPreview(null)
                    },
                )
            }
            ReaderSwitch("Не выключать экран", preferences.keepScreenOn) { checked ->
                onAction(ReaderSettingsUiAction.KeepScreenOn(checked))
            }
            ReaderSwitch("Открывать на весь экран", preferences.startFullscreen) { checked ->
                onAction(ReaderSettingsUiAction.StartFullscreen(checked))
            }
            if (writeFailed) {
                Text("Не удалось сохранить настройки чтения", color = MaterialTheme.colorScheme.error)
            }
            TextButton(onClick = onHideControls, modifier = Modifier.padding(vertical = 8.dp)) {
                Text("Скрыть панели до касания")
            }
        }
    }
}

@Composable
private fun ReaderSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
