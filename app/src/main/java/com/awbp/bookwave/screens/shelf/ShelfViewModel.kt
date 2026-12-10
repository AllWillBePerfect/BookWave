package com.awbp.bookwave.screens.shelf

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awbp.bookwave.core.library.BookLibraryRepository
import com.awbp.bookwave.core.library.LocalBook
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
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
    val hasImportError: Boolean = false,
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
) : ViewModel() {
    private val _state = MutableStateFlow(ShelfUiState(isLoading = true))
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.books.collect { result ->
                _state.update { state ->
                    state.copy(
                        books = result.getOrDefault(state.books),
                        isLoading = false,
                        hasLoadError = result.isFailure,
                    )
                }
            }
        }
    }

    fun importPdf(uri: Uri) {
        if (_state.value.isImporting) return

        _state.update { it.copy(isImporting = true, hasImportError = false) }
        viewModelScope.launch {
            try {
                repository.importPdf(uri)
            } catch (exception: Exception) {
                if (exception !is IOException && exception !is SecurityException) throw exception
                _state.update { it.copy(hasImportError = true) }
            } finally {
                _state.update { it.copy(isImporting = false) }
            }
        }
    }
}
