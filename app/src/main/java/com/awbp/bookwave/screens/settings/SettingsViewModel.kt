package com.awbp.bookwave.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.ThemeMode
import com.awbp.bookwave.core.model.UserSettings
import com.awbp.bookwave.core.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SettingsUiState {
    data object Loading : SettingsUiState
    data class Success(
        val userSettings: UserSettings = UserSettings.default(),
        val themeWriteFailed: Boolean = false,
    ) : SettingsUiState
}

sealed interface SettingsUiAction {
    data class SetThemeMode(
        val themeMode: ThemeMode
    ) : SettingsUiAction

    data class SetDocumentCovers(val enabled: Boolean) : SettingsUiAction
    data object SwitchIsOledMode : SettingsUiAction
    data object SwitchIsDynamicColor : SettingsUiAction
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
) : ViewModel() {

    private val themeWriteFailed = MutableStateFlow(false)

    val uiState = combine(repository.userSettings, themeWriteFailed) { settings, failed ->
        SettingsUiState.Success(settings, failed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState.Loading)

    fun onAction(action: SettingsUiAction) {
        viewModelScope.launch {
            val result = when (action) {
                is SettingsUiAction.SetDocumentCovers -> repository.setUseDocumentCovers(action.enabled)
                is SettingsUiAction.SetThemeMode -> repository.setThemeMode(action.themeMode)
                SettingsUiAction.SwitchIsOledMode -> repository.toggleOledMode()
                SettingsUiAction.SwitchIsDynamicColor -> repository.toggleDynamicColor()
            }
            themeWriteFailed.value = result is AppResult.Failure
        }
    }
}
