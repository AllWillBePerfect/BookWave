package com.awbp.bookwave.screens.pdfreader

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.awbp.bookwave.Route
import com.awbp.bookwave.core.library.BookmarkRepository
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.PdfBookmark
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BookmarksUiState(
    val items: List<PdfBookmark> = emptyList(),
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val writeFailed: Boolean = false,
    val saving: Boolean = false,
)

sealed interface BookmarksUiAction {
    data class Add(val page: Int) : BookmarksUiAction
    data class Remove(val page: Int) : BookmarksUiAction
    data class SaveNote(val page: Int, val note: String) : BookmarksUiAction
}

@HiltViewModel
class BookmarksViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: BookmarkRepository,
) : ViewModel() {
    private val bookId = savedStateHandle.toRoute<Route.PdfReader>().bookId
    private val _uiState = MutableStateFlow(BookmarksUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeBookmarks(bookId).collect { result ->
                _uiState.update { current ->
                    when (result) {
                        is AppResult.Success -> current.copy(items = result.value, loading = false, loadFailed = false)
                        is AppResult.Failure -> current.copy(loading = false, loadFailed = true)
                    }
                }
            }
        }
    }

    fun onAction(action: BookmarksUiAction) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(saving = true, writeFailed = false) }
        viewModelScope.launch {
            val result = when (action) {
                is BookmarksUiAction.Add -> repository.addBookmark(bookId, action.page)
                is BookmarksUiAction.Remove -> repository.removeBookmark(bookId, action.page)
                is BookmarksUiAction.SaveNote -> repository.updateBookmarkNote(bookId, action.page, action.note)
            }
            _uiState.update { it.copy(saving = false, writeFailed = result is AppResult.Failure) }
        }
    }
}
