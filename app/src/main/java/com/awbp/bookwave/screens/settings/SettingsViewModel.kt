package com.awbp.bookwave.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.settings.SettingsRepository
import com.awbp.bookwave.core.settings.ThemeMode
import com.awbp.bookwave.core.model.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SettingsUiState {
    data object Loading : SettingsUiState
    data class Success(
        val userSettings: UserSettings = UserSettings(),
    ) : SettingsUiState
}

sealed interface SettingsUiAction {
    data class SetThemeMode(
        val themeMode: ThemeMode
    ) : SettingsUiAction

    data object SwitchIsOledMode : SettingsUiAction
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
) : ViewModel() {

    val uiState = repository.userSettings.map { settings ->
        SettingsUiState.Success(settings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState.Loading)

    val userSettingsState = uiState.map { state ->
        when (state) {
            is SettingsUiState.Success -> state.userSettings
            SettingsUiState.Loading -> UserSettings()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    private val _themeWriteFailed = MutableStateFlow(false)
    val themeWriteFailed = _themeWriteFailed.asStateFlow()

    fun handle(action: SettingsUiAction) {
        viewModelScope.launch {
            val result = when (action) {
                is SettingsUiAction.SetThemeMode -> repository.setThemeMode(action.themeMode)
                SettingsUiAction.SwitchIsOledMode -> repository.toggleOledMode()
            }
            _themeWriteFailed.value = result is AppResult.Failure
        }
    }
}
