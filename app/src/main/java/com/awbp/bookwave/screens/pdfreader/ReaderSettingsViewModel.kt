package com.awbp.bookwave.screens.pdfreader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.PageTheme
import com.awbp.bookwave.core.model.ReaderSettings
import com.awbp.bookwave.core.model.ReadingMode
import com.awbp.bookwave.core.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReaderSettingsUiState(
    val preferences: ReaderSettings? = null,
    val writeFailed: Boolean = false,
)

sealed interface ReaderSettingsUiAction {
    data class SetTheme(val theme: PageTheme) : ReaderSettingsUiAction
    data class SetReadingMode(val mode: ReadingMode) : ReaderSettingsUiAction
    data class SetSpacing(val dp: Int) : ReaderSettingsUiAction
    data class SetBrightness(val level: Float?) : ReaderSettingsUiAction
    data class KeepScreenOn(val enabled: Boolean) : ReaderSettingsUiAction
    data class StartFullscreen(val enabled: Boolean) : ReaderSettingsUiAction
}

internal fun ReaderSettings.withAction(action: ReaderSettingsUiAction): ReaderSettings =
    when (action) {
        is ReaderSettingsUiAction.SetTheme -> copy(theme = action.theme)
        is ReaderSettingsUiAction.SetReadingMode -> copy(readingMode = action.mode)
        is ReaderSettingsUiAction.SetSpacing -> copy(pageSpacingDp = action.dp)
        is ReaderSettingsUiAction.SetBrightness -> copy(brightness = action.level)
        is ReaderSettingsUiAction.KeepScreenOn -> copy(keepScreenOn = action.enabled)
        is ReaderSettingsUiAction.StartFullscreen -> copy(startFullscreen = action.enabled)
    }

@HiltViewModel
class ReaderSettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
) : ViewModel() {
    private val writeFailed = MutableStateFlow(false)

    val uiState = combine(repository.readerSettings, writeFailed) { settings, failed ->
        ReaderSettingsUiState(settings, failed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReaderSettingsUiState())

    fun onAction(action: ReaderSettingsUiAction) {
        viewModelScope.launch {
            val result = repository.updateReaderSettings { it.withAction(action) }
            writeFailed.value = result is AppResult.Failure
        }
    }
}
