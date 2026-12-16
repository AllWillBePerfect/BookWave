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
        val userSettings: UserSettings = UserSettings.default(),
    ) : SettingsUiState
}

sealed interface SettingsUiAction {
    data class SetThemeMode(
        val themeMode: ThemeMode
    ) : SettingsUiAction

    data object SwitchIsOledMode : SettingsUiAction
    data object SwitchIsDynamicColor : SettingsUiAction
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
) : ViewModel() {

    val uiState = repository.userSettings.map { settings ->
        SettingsUiState.Success(settings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState.Loading)

    private val _themeWriteFailed = MutableStateFlow(false)
    val themeWriteFailed = _themeWriteFailed.asStateFlow()

    private val _layoutWriteFailed = MutableStateFlow(false)
    val layoutWriteFailed = _layoutWriteFailed.asStateFlow()

    fun toggleShelfLayout() {
        viewModelScope.launch {
            _layoutWriteFailed.value = repository.toggleShelfLayout() is AppResult.Failure
        }
    }

    fun handle(action: SettingsUiAction) {
        viewModelScope.launch {
            val result = when (action) {
                is SettingsUiAction.SetThemeMode -> repository.setThemeMode(action.themeMode)
                SettingsUiAction.SwitchIsOledMode -> repository.toggleOledMode()
                SettingsUiAction.SwitchIsDynamicColor -> repository.toggleDynamicColor()
            }
            _themeWriteFailed.value = result is AppResult.Failure
        }
    }
}
