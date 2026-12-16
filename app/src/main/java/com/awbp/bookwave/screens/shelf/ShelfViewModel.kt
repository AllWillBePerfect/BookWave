package com.awbp.bookwave.screens.shelf

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awbp.bookwave.core.library.BookLibraryRepository
import com.awbp.bookwave.core.library.LibraryError
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.ShelfLayout
import com.awbp.bookwave.core.settings.SettingsRepository
import com.awbp.bookwave.domain.library.ImportBookUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShelfUiState(
    val layout: ShelfLayout = ShelfLayout.GRID,
    val layoutWriteFailed: Boolean = false,
    val books: List<Book> = emptyList(),
    val isLoading: Boolean = false,
    val isImporting: Boolean = false,
    val hasLoadError: Boolean = false,
    val importError: LibraryError? = null,
    val hasFavoriteError: Boolean = false,
) {
    val lastOpenedBook: Book? = books
        .maxByOrNull { it.lastOpenedAt ?: Long.MIN_VALUE }
        ?.takeIf { it.lastOpenedAt != null }

    companion object {
        fun fake(): ShelfUiState = ShelfUiState(
            books = listOf(
                Book("preview-1", "Мастер и Маргарита"),
                Book("preview-2", "Пикник на обочине"),
                Book("preview-3", "Маленький принц"),
                Book("preview-4", "Дюна", "Фрэнк Герберт", pageCount = 349, lastPageIndex = 156, lastOpenedAt = 1L),
            ),
        )
    }
}

sealed interface ShelfUiAction {
    data object ToggleLayout : ShelfUiAction
    data class ToggleFavorite(val bookId: String) : ShelfUiAction
    data class ImportBook(val uri: Uri) : ShelfUiAction
}

@HiltViewModel
class ShelfViewModel @Inject constructor(
    private val repository: BookLibraryRepository,
    private val settings: SettingsRepository,
    private val importBook: ImportBookUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ShelfUiState(isLoading = true))
    val uiState = combine(
        _uiState,
        settings.userSettings.map { it.shelfLayout }.distinctUntilChanged(),
    ) { state, layout -> state.copy(layout = layout) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShelfUiState(isLoading = true))

    init {
        viewModelScope.launch { repository.fillMissingMetadata() }
        viewModelScope.launch {
            repository.books.collect { result ->
                _uiState.update { state ->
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

    suspend fun loadCover(bookId: String) = repository.getCover(bookId)

    fun onAction(action: ShelfUiAction) {
        when (action) {
            ShelfUiAction.ToggleLayout -> toggleLayout()
            is ShelfUiAction.ToggleFavorite -> toggleFavorite(action.bookId)
            is ShelfUiAction.ImportBook -> startImport(action.uri)
        }
    }

    private fun toggleLayout() {
        viewModelScope.launch {
            val result = settings.toggleShelfLayout()
            _uiState.update { it.copy(layoutWriteFailed = result is AppResult.Failure) }
        }
    }

    private fun toggleFavorite(bookId: String) {
        viewModelScope.launch {
            val result = repository.toggleFavorite(bookId)
            _uiState.update { it.copy(hasFavoriteError = result is AppResult.Failure) }
        }
    }

    private fun startImport(uri: Uri) {
        if (_uiState.value.isImporting) return

        _uiState.update { it.copy(isImporting = true, importError = null) }
        viewModelScope.launch {
            try {
                val result = importBook(uri)
                val error = when (result) {
                    is AppResult.Success -> null
                    is AppResult.Failure -> result.error
                }
                _uiState.update { it.copy(importError = error) }
            } finally {
                _uiState.update { it.copy(isImporting = false) }
            }
        }
    }
}
