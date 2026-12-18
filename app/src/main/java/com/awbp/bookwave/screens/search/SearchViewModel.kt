package com.awbp.bookwave.screens.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awbp.bookwave.core.library.BookLibraryRepository
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.ShelfFilters
import com.awbp.bookwave.core.settings.SettingsRepository
import com.awbp.bookwave.domain.library.FilterAndSortBooksUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface SearchUiState {
    data object Loading : SearchUiState
    data object Error : SearchUiState
    data class Success(val books: List<Book>, val libraryEmpty: Boolean) : SearchUiState
}

sealed interface SearchUiAction {
    data class SetQuery(val text: String) : SearchUiAction
    data class SetFilters(val filters: ShelfFilters) : SearchUiAction
    data class ToggleFavorite(val id: String) : SearchUiAction
    data object Reset : SearchUiAction
    data object Retry : SearchUiAction
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: BookLibraryRepository,
    settings: SettingsRepository,
    filterAndSort: FilterAndSortBooksUseCase,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private companion object {
        const val QUERY = "query"
        const val FILTERS = "filters"
    }

    val query = savedStateHandle.getStateFlow(QUERY, "")
    val filters = savedStateHandle.getStateFlow(FILTERS, ShelfFilters())
    private val reload = MutableStateFlow(0)
    private val favoriteError = MutableStateFlow(false)
    val favoriteFailed = favoriteError.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState = reload.flatMapLatest {
        combine(
            repository.books,
            query,
            filters,
            settings.userSettings.map { it.bookSortOrder }.distinctUntilChanged(),
        ) { result, text, filters, order ->
            when (result) {
                is AppResult.Failure -> SearchUiState.Error
                is AppResult.Success -> SearchUiState.Success(
                    books = filterAndSort(result.value, text, filters, order),
                    libraryEmpty = result.value.isEmpty(),
                )
            }
        }.onStart { emit(SearchUiState.Loading) }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState.Loading)

    suspend fun loadCover(id: String) = repository.getCover(id)

    fun onAction(action: SearchUiAction) {
        when (action) {
            is SearchUiAction.SetQuery -> savedStateHandle[QUERY] = action.text
            is SearchUiAction.SetFilters -> savedStateHandle[FILTERS] = action.filters
            is SearchUiAction.ToggleFavorite -> viewModelScope.launch {
                favoriteError.value = repository.toggleFavorite(action.id) is AppResult.Failure
            }
            SearchUiAction.Reset -> {
                savedStateHandle[QUERY] = ""
                savedStateHandle[FILTERS] = ShelfFilters()
            }
            SearchUiAction.Retry -> reload.update { it + 1 }
        }
    }
}
