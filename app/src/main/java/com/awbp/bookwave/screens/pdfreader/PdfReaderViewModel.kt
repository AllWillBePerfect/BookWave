package com.awbp.bookwave.screens.pdfreader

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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface PdfReaderUiState {
    data object Loading : PdfReaderUiState
    data object Unavailable : PdfReaderUiState
    data class Ready(val uri: Uri, val pageIndex: Int, val bookId: String) : PdfReaderUiState
}

sealed interface PdfReaderUiAction {
    data object Opened : PdfReaderUiAction
    data class PageChanged(val pageIndex: Int) : PdfReaderUiAction
}

@HiltViewModel
class PdfReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: BookLibraryRepository,
) : ViewModel() {
    private val bookId = savedStateHandle.toRoute<Route.PdfReader>().bookId
    private val writes = Mutex()
    private var currentPage = 0
    private val _uiState = MutableStateFlow<PdfReaderUiState>(PdfReaderUiState.Loading)
    val uiState = _uiState.asStateFlow()

    fun onAction(action: PdfReaderUiAction) {
        when (action) {
            PdfReaderUiAction.Opened -> viewModelScope.launch { repository.markOpened(bookId) }
            is PdfReaderUiAction.PageChanged -> savePage(action.pageIndex)
        }
    }

    private fun savePage(pageIndex: Int) {
        if (pageIndex == currentPage) return
        currentPage = pageIndex
        viewModelScope.launch {
            withContext(NonCancellable) {
                writes.withLock {
                    if (pageIndex == currentPage) repository.savePageIndex(bookId, pageIndex)
                }
            }
        }
    }

    init {
        viewModelScope.launch {
            _uiState.value = when (val result = repository.getBookUri(bookId)) {
                is AppResult.Success -> {
                    val progress = repository.lastPageIndex(bookId)
                    currentPage = (progress as? AppResult.Success)?.value ?: 0
                    PdfReaderUiState.Ready(result.value, currentPage, bookId)
                }
                is AppResult.Failure -> PdfReaderUiState.Unavailable
            }
        }
    }
}
