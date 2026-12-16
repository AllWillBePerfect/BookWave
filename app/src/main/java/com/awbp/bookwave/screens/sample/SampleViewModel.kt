package com.awbp.bookwave.screens.sample

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SampleUiAction { Increment, Decrement }

@HiltViewModel
class SampleViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(0)
    val uiState = _uiState.asStateFlow()

    fun onAction(action: SampleUiAction) {
        _uiState.value += when (action) {
            SampleUiAction.Increment -> 1
            SampleUiAction.Decrement -> -1
        }
    }
}
