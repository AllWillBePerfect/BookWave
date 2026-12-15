package com.awbp.bookwave.screens.shelf

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awbp.bookwave.core.library.BookLibraryRepository
import com.awbp.bookwave.core.library.LibraryError
import com.awbp.bookwave.core.library.LocalBook
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.domain.library.ImportBookUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShelfUiState(
    val books: List<LocalBook> = emptyList(),
    val isLoading: Boolean = false,
    val isImporting: Boolean = false,
    val hasLoadError: Boolean = false,
    val importError: LibraryError? = null,
    val deletingBookIds: Set<String> = emptySet(),
    val hasDeleteError: Boolean = false,
) {
    companion object {
        fun fake(): ShelfUiState = ShelfUiState(
            books = listOf(
                LocalBook("preview-1", "Мастер и Маргарита"),
                LocalBook("preview-2", "Пикник на обочине"),
                LocalBook("preview-3", "Маленький принц"),
                LocalBook("preview-4", "Дюна"),
            ),
        )
    }
}

@HiltViewModel
class ShelfViewModel @Inject constructor(
    private val repository: BookLibraryRepository,
    private val importBook: ImportBookUseCase,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val _state = MutableStateFlow(ShelfUiState(isLoading = true))
    val state = _state.asStateFlow()

    val listMode = savedStateHandle.getStateFlow("listMode", false)

    fun toggleLayout() {
        savedStateHandle["listMode"] = !listMode.value
    }

    init {
        viewModelScope.launch {
            repository.books.collect { result ->
                _state.update { state ->
                    state.copy(
                        books = when (result) {
                            is AppResult.Success -> result.value
                            is AppResult.Failure -> state.books
                        },
                        isLoading = false,
                        hasLoadError = result is AppResult.Failure,
                    )
                }
            }
        }
    }

    fun deletePdf(bookId: String) {
        if (bookId in _state.value.deletingBookIds) return

        _state.update {
            it.copy(deletingBookIds = it.deletingBookIds + bookId, hasDeleteError = false)
        }
        viewModelScope.launch {
            try {
                val result = repository.deletePdf(bookId)
                _state.update { it.copy(hasDeleteError = result is AppResult.Failure) }
            } finally {
                _state.update { it.copy(deletingBookIds = it.deletingBookIds - bookId) }
            }
        }
    }

    fun importPdf(uri: Uri) {
        if (_state.value.isImporting) return

        _state.update { it.copy(isImporting = true, importError = null) }
        viewModelScope.launch {
            try {
                val result = importBook(uri)
                val error = when (result) {
                    is AppResult.Success -> null
                    is AppResult.Failure -> result.error
                }
                _state.update { it.copy(importError = error) }
            } finally {
                _state.update { it.copy(isImporting = false) }
            }
        }
    }
}
