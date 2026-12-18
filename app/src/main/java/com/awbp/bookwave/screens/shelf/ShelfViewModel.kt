package com.awbp.bookwave.screens.shelf

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.awbp.bookwave.core.library.BookLibraryRepository
import com.awbp.bookwave.core.library.LibraryError
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.BookSortOrder
import com.awbp.bookwave.core.model.ShelfFilters
import com.awbp.bookwave.core.model.ShelfLayout
import com.awbp.bookwave.core.settings.SettingsRepository
import com.awbp.bookwave.domain.library.FilterAndSortBooksUseCase
import com.awbp.bookwave.domain.library.ImportBookUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ShelfUiState {
    data object Loading : ShelfUiState
    data class Error(val error: LibraryError) : ShelfUiState

    data class Success(
        val layout: ShelfLayout = ShelfLayout.GRID,
        val layoutWriteFailed: Boolean = false,
        val sortWriteFailed: Boolean = false,
        val books: List<Book> = emptyList(),
        val lastOpenedBook: Book? = null,
        val searchQuery: String = "",
        val filters: ShelfFilters = ShelfFilters(),
        val sortOrder: BookSortOrder = BookSortOrder.NEWEST_FIRST,
        val hasNoMatches: Boolean = false,
        val isImporting: Boolean = false,
        val hasLoadError: Boolean = false,
        val importError: LibraryError? = null,
        val hasFavoriteError: Boolean = false,
    ) : ShelfUiState

    companion object {
        fun fake(): Success {
            val books = listOf(
                Book("preview-1", "Мастер и Маргарита"),
                Book("preview-2", "Пикник на обочине"),
                Book("preview-3", "Маленький принц"),
                Book("preview-4", "Дюна", "Фрэнк Герберт", pageCount = 349, lastPageIndex = 156, lastOpenedAt = 1L),
            )
            return Success(books = books, lastOpenedBook = books.lastOpened())
        }
    }
}

private fun List<Book>.lastOpened(): Book? =
    maxByOrNull { it.lastOpenedAt ?: Long.MIN_VALUE }?.takeIf { it.lastOpenedAt != null }

private data class ShelfOperations(
    val isImporting: Boolean = false,
    val importError: LibraryError? = null,
    val hasFavoriteError: Boolean = false,
    val layoutWriteFailed: Boolean = false,
    val sortWriteFailed: Boolean = false,
)

internal fun Flow<AppResult<List<Book>, LibraryError>>.shelfStates(): Flow<ShelfUiState> =
    runningFold<AppResult<List<Book>, LibraryError>, ShelfUiState>(ShelfUiState.Loading) { previous, result ->
        when (result) {
            is AppResult.Success -> ShelfUiState.Success(
                books = result.value,
                lastOpenedBook = result.value.lastOpened(),
            )
            is AppResult.Failure -> if (previous is ShelfUiState.Success) {
                previous.copy(hasLoadError = true)
            } else {
                ShelfUiState.Error(result.error)
            }
        }
    }

internal fun ShelfUiState.Success.withResults(
    filterAndSort: FilterAndSortBooksUseCase,
    query: String,
    filters: ShelfFilters,
    order: BookSortOrder,
): ShelfUiState.Success {
    val results = filterAndSort(books, query, filters, order)
    return copy(
        books = results,
        searchQuery = query,
        filters = filters,
        sortOrder = order,
        hasNoMatches = books.isNotEmpty() && results.isEmpty(),
    )
}

sealed interface ShelfUiAction {
    data class SetSearchQuery(val query: String) : ShelfUiAction
    data class SetFilters(val filters: ShelfFilters) : ShelfUiAction
    data class SetSortOrder(val order: BookSortOrder) : ShelfUiAction
    data object Retry : ShelfUiAction
    data object ToggleLayout : ShelfUiAction
    data class ToggleFavorite(val bookId: String) : ShelfUiAction
    data class ImportBook(val uri: Uri) : ShelfUiAction
}

@HiltViewModel
class ShelfViewModel @Inject constructor(
    private val repository: BookLibraryRepository,
    private val settings: SettingsRepository,
    private val importBook: ImportBookUseCase,
    private val savedStateHandle: SavedStateHandle,
    filterAndSort: FilterAndSortBooksUseCase,
) : ViewModel() {
    private companion object {
        const val QUERY = "shelf_query"
        const val FILTERS = "shelf_filters"
    }

    private val operations = MutableStateFlow(ShelfOperations())

    val searchQuery = savedStateHandle.getStateFlow(QUERY, "")

    private val reload = MutableStateFlow(0)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val results = combine(
        // stateIn supplies the initial Loading. Keep the existing grid on resubscription.
        reload.flatMapLatest { repository.books.shelfStates() }.drop(1),
        searchQuery,
        savedStateHandle.getStateFlow(FILTERS, ShelfFilters()),
        settings.userSettings.map { it.bookSortOrder }.distinctUntilChanged(),
    ) { library, query, filters, order ->
        if (library is ShelfUiState.Success) library.withResults(filterAndSort, query, filters, order)
        else library
    }.flowOn(Dispatchers.Default)

    val uiState = combine(
        results,
        settings.userSettings.map { it.shelfLayout }.distinctUntilChanged(),
        operations,
    ) { library, layout, actions ->
        if (library !is ShelfUiState.Success) return@combine library
        library.copy(
            layout = layout,
            isImporting = actions.isImporting,
            importError = actions.importError,
            hasFavoriteError = actions.hasFavoriteError,
            layoutWriteFailed = actions.layoutWriteFailed,
            sortWriteFailed = actions.sortWriteFailed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShelfUiState.Loading)

    init {
        viewModelScope.launch { repository.fillMissingMetadata() }
    }

    suspend fun loadCover(bookId: String) = repository.getCover(bookId)

    fun onAction(action: ShelfUiAction) {
        when (action) {
            is ShelfUiAction.SetSearchQuery -> savedStateHandle[QUERY] = action.query
            is ShelfUiAction.SetFilters -> savedStateHandle[FILTERS] = action.filters
            is ShelfUiAction.SetSortOrder -> viewModelScope.launch {
                val result = settings.setBookSortOrder(action.order)
                operations.update { it.copy(sortWriteFailed = result is AppResult.Failure) }
            }
            ShelfUiAction.Retry -> reload.update { it + 1 }
            ShelfUiAction.ToggleLayout -> toggleLayout()
            is ShelfUiAction.ToggleFavorite -> toggleFavorite(action.bookId)
            is ShelfUiAction.ImportBook -> startImport(action.uri)
        }
    }

    private fun toggleLayout() {
        viewModelScope.launch {
            val result = settings.toggleShelfLayout()
            operations.update { it.copy(layoutWriteFailed = result is AppResult.Failure) }
        }
    }

    private fun toggleFavorite(bookId: String) {
        viewModelScope.launch {
            val result = repository.toggleFavorite(bookId)
            operations.update { it.copy(hasFavoriteError = result is AppResult.Failure) }
        }
    }

    private fun startImport(uri: Uri) {
        if (operations.value.isImporting) return

        operations.update { it.copy(isImporting = true, importError = null) }
        viewModelScope.launch {
            try {
                val result = importBook(uri)
                val error = when (result) {
                    is AppResult.Success -> null
                    is AppResult.Failure -> result.error
                }
                operations.update { it.copy(importError = error) }
            } finally {
                operations.update { it.copy(isImporting = false) }
            }
        }
    }
}
