package com.awbp.bookwave.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.settings.SettingsRepository
import com.awbp.bookwave.core.settings.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
) : ViewModel() {
    val themeMode = repository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    private val _themeWriteFailed = MutableStateFlow(false)
    val themeWriteFailed = _themeWriteFailed.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            val result = repository.setThemeMode(mode)
            _themeWriteFailed.value = result is AppResult.Failure
        }
    }
}
