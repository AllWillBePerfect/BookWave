package com.awbp.bookwave.screens.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.awbp.bookwave.Route
import com.awbp.bookwave.core.library.BookLibraryRepository
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.BookDetails
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BookDetailsUiState(
    val details: BookDetails? = null,
    val loading: Boolean = true,
    val deleting: Boolean = false,
    val deleted: Boolean = false,
    val deleteFailed: Boolean = false,
    val favoriteFailed: Boolean = false,
)

sealed interface BookDetailsUiAction {
    data object ToggleFavorite : BookDetailsUiAction
    data object Delete : BookDetailsUiAction
}

@HiltViewModel
class BookDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: BookLibraryRepository,
) : ViewModel() {
    private val bookId = savedStateHandle.toRoute<Route.BookDetails>().bookId
    private val _uiState = MutableStateFlow(BookDetailsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeDetails(bookId).collect { result ->
                val details = when (result) {
                    is AppResult.Success -> result.value
                    is AppResult.Failure -> null
                }
                _uiState.update {
                    if (it.deleting || it.deleted) it else it.copy(details = details, loading = false)
                }
            }
        }
    }

    suspend fun loadCover(id: String) = repository.getCover(id)

    fun onAction(action: BookDetailsUiAction) {
        if (_uiState.value.deleting || _uiState.value.deleted) return
        when (action) {
            BookDetailsUiAction.ToggleFavorite -> toggleFavorite()
            BookDetailsUiAction.Delete -> delete()
        }
    }

    private fun toggleFavorite() {
        viewModelScope.launch {
            val result = repository.toggleFavorite(bookId)
            _uiState.update { it.copy(favoriteFailed = result is AppResult.Failure) }
        }
    }

    private fun delete() {
        _uiState.update { it.copy(deleting = true, deleteFailed = false) }
        viewModelScope.launch {
            val result = repository.deleteBook(bookId)
            _uiState.update {
                it.copy(
                    deleting = false,
                    deleted = result is AppResult.Success,
                    deleteFailed = result is AppResult.Failure,
                )
            }
        }
    }
}
