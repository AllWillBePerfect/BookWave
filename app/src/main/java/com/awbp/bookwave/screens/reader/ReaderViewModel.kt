package com.awbp.bookwave.screens.reader

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.awbp.bookwave.Route
import com.awbp.bookwave.core.library.BookLibraryRepository
import com.awbp.bookwave.core.model.AppResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ReaderUiState {
    data object Loading : ReaderUiState
    data object Unavailable : ReaderUiState
    data class Ready(val uri: Uri) : ReaderUiState
}

@HiltViewModel
class ReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: BookLibraryRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<ReaderUiState>(ReaderUiState.Loading)
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val bookId = savedStateHandle.toRoute<Route.Reader>().bookId
            _state.value = when (val result = repository.getPdfUri(bookId)) {
                is AppResult.Success -> ReaderUiState.Ready(result.value)
                is AppResult.Failure -> ReaderUiState.Unavailable
            }
        }
    }
}
