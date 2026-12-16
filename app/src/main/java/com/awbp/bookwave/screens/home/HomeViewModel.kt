package com.awbp.bookwave.screens.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

enum class HomeTab { Books, Audiobooks }

sealed interface HomeUiAction {
    data class SelectTab(val tab: HomeTab) : HomeUiAction
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val uiState = savedStateHandle.getStateFlow(TAB, HomeTab.Books)

    fun onAction(action: HomeUiAction) {
        when (action) {
            is HomeUiAction.SelectTab -> savedStateHandle[TAB] = action.tab
        }
    }

    private companion object {
        const val TAB = "selected_tab"
    }
}
