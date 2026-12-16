package com.awbp.bookwave.screens.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.awbp.bookwave.Route
import com.awbp.bookwave.core.library.BookDetails
import com.awbp.bookwave.core.library.BookLibraryRepository
import com.awbp.bookwave.core.model.AppResult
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

@HiltViewModel
class BookDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: BookLibraryRepository,
) : ViewModel() {
    private val bookId = savedStateHandle.toRoute<Route.BookDetails>().bookId
    private val _state = MutableStateFlow(BookDetailsUiState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeDetails(bookId).collect { result ->
                val details = when (result) {
                    is AppResult.Success -> result.value
                    is AppResult.Failure -> null
                }
                _state.update {
                    if (it.deleting || it.deleted) it else it.copy(details = details, loading = false)
                }
            }
        }
    }

    suspend fun loadCover(id: String) = repository.getCover(id)

    fun toggleFavorite() {
        if (_state.value.deleting) return
        viewModelScope.launch {
            val result = repository.toggleFavorite(bookId)
            _state.update { it.copy(favoriteFailed = result is AppResult.Failure) }
        }
    }

    fun delete() {
        if (_state.value.deleting) return
        _state.update { it.copy(deleting = true, deleteFailed = false) }
        viewModelScope.launch {
            val result = repository.deletePdf(bookId)
            _state.update {
                it.copy(
                    deleting = false,
                    deleted = result is AppResult.Success,
                    deleteFailed = result is AppResult.Failure,
                )
            }
        }
    }
}
