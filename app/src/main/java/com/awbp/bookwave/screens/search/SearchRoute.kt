package com.awbp.bookwave.screens.search

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.component.BookWaveBottomSheet
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.FileType
import com.awbp.bookwave.core.model.ShelfFilters
import com.awbp.bookwave.core.ui.book.BookListItem
import com.awbp.bookwave.core.ui.book.rememberBookCover
import com.awbp.bookwave.screens.search.widget.BookSearchBar
import com.awbp.bookwave.screens.search.widget.ShelfFilterOptions
import java.io.File

@Composable
fun SearchRoute(
    onBack: () -> Unit,
    onBookClick: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val favoriteFailed by viewModel.favoriteFailed.collectAsStateWithLifecycle()
    SearchScreen(
        state = state,
        query = query,
        filters = filters,
        favoriteFailed = favoriteFailed,
        onBack = onBack,
        onBookClick = onBookClick,
        onAction = viewModel::onAction,
        loadCover = viewModel::loadCover,
    )
}

@Composable
internal fun SearchScreen(
    state: SearchUiState,
    query: String,
    filters: ShelfFilters,
    favoriteFailed: Boolean,
    onBack: () -> Unit,
    onBookClick: (String) -> Unit,
    onAction: (SearchUiAction) -> Unit,
    loadCover: suspend (String) -> File?,
) {
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val listState = key(query, filters) { rememberLazyListState() }
    BookWaveBottomSheet(visible = showFilters, onDismissRequest = { showFilters = false }) {
        ShelfFilterOptions(filters) {
            onAction(SearchUiAction.SetFilters(it))
            showFilters = false
        }
    }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(8.dp))
            BookSearchBar(
                query = query,
                filters = filters,
                onQuery = { onAction(SearchUiAction.SetQuery(it)) },
                onFilters = { onAction(SearchUiAction.SetFilters(it)) },
                onOpenFilters = { showFilters = true },
                onBack = { focus.clearFocus(); onBack() },
            )
            if (favoriteFailed) {
                Text(stringResource(R.string.favorite_error), color = MaterialTheme.colorScheme.error)
            }
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                when (state) {
                    SearchUiState.Loading -> CircularProgressIndicator()
                    SearchUiState.Error -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.shelf_load_failed))
                        TextButton(onClick = { onAction(SearchUiAction.Retry) }) {
                            Text(stringResource(R.string.shelf_retry))
                        }
                    }
                    is SearchUiState.Success -> when {
                        state.libraryEmpty -> Text(stringResource(R.string.shelf_no_books))
                        state.books.isEmpty() -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.shelf_no_matches))
                            TextButton(onClick = { onAction(SearchUiAction.Reset) }) {
                                Text(stringResource(R.string.shelf_reset_search))
                            }
                        }
                        else -> LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.books, key = { it.id }) { book ->
                                BookListItem(
                                    title = book.title,
                                    author = book.author,
                                    fileType = book.fileType,
                                    cover = rememberBookCover(book.id, loadCover),
                                    lastPageIndex = book.lastPageIndex,
                                    pageCount = book.pageCount,
                                    epubProgress = book.epubProgress,
                                    isFavorite = book.isFavorite,
                                    onFavoriteClick = { onAction(SearchUiAction.ToggleFavorite(book.id)) },
                                    onOpen = {
                                        focus.clearFocus()
                                        onBookClick(book.id)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewSearchScreen() = PreviewTheme {
    SearchScreen(
        state = SearchUiState.Success(
            books = listOf(
                Book("1", "Дюна", "Фрэнк Герберт", isFavorite = true),
                Book("2", "Дети Дюны", "Фрэнк Герберт", fileType = FileType.EPUB),
            ),
            libraryEmpty = false,
        ),
        query = "Дюн",
        filters = ShelfFilters(),
        favoriteFailed = false,
        onBack = {}, onBookClick = {}, onAction = {}, loadCover = { null },
    )
}
