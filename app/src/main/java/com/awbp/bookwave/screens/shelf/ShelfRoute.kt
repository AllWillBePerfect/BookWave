package com.awbp.bookwave.screens.shelf

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.component.BookWaveBottomSheet
import com.awbp.bookwave.core.designsystem.component.BookWaveIcon
import com.awbp.bookwave.core.designsystem.component.BookWaveScaffoldWrapper
import com.awbp.bookwave.core.designsystem.model.ImageSourceType
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.core.library.LibraryError
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.ShelfLayout
import com.awbp.bookwave.core.ui.book.BookCardItem
import com.awbp.bookwave.core.ui.book.BookListItem
import com.awbp.bookwave.core.ui.book.rememberBookCover
import com.awbp.bookwave.core.model.ShelfFilters
import com.awbp.bookwave.screens.shelf.widget.ShelfFilterOptions
import com.awbp.bookwave.screens.shelf.widget.ShelfSearchBar
import com.awbp.bookwave.screens.shelf.widget.ShelfSortOptions
import java.io.File

@Composable
fun ShelfScreenRoute(
    onBookClick: (String) -> Unit,
    onContinueReading: (Book) -> Unit,
    viewModel: ShelfViewModel = hiltViewModel(),
    onBackClick: (() -> Unit)? = null,
) {
    ShelfScreen(onBackClick = onBackClick) {
        ShelfContentRoute(
            onBookClick = onBookClick,
            onContinueReading = onContinueReading,
            viewModel = viewModel,
        )
    }
}

@Composable
fun ShelfContentRoute(
    onBookClick: (String) -> Unit,
    onContinueReading: (Book) -> Unit,
    viewModel: ShelfViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val openBookPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.onAction(ShelfUiAction.ImportBook(it)) }
    }

    when (val shelf = state) {
        ShelfUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is ShelfUiState.Error -> Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(stringResource(R.string.shelf_load_failed), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { viewModel.onAction(ShelfUiAction.Retry) }) {
                Text(stringResource(R.string.shelf_retry))
            }
        }
        is ShelfUiState.Success -> ShelfContent(
            state = shelf,
            query = query,
            onAction = viewModel::onAction,
            onToggleLayout = { viewModel.onAction(ShelfUiAction.ToggleLayout) },
            onImportClick = { openBookPicker.launch(arrayOf("application/pdf", "application/epub+zip")) },
            onBookClick = onBookClick,
            onContinueReading = onContinueReading,
            onFavoriteClick = { viewModel.onAction(ShelfUiAction.ToggleFavorite(it)) },
            loadCover = viewModel::loadCover,
        )
    }
}

@Composable
private fun ShelfScreen(
    onBackClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    BookWaveScaffoldWrapper(
        title = "Полка",
        onNavigationIconClick = onBackClick,
    ) {
        content()
    }
}

@Composable
internal fun ShelfContent(
    state: ShelfUiState.Success,
    query: String = state.searchQuery,
    onAction: (ShelfUiAction) -> Unit = {},
    onToggleLayout: () -> Unit = {},
    onBookClick: (String) -> Unit = {},
    onContinueReading: (Book) -> Unit = {},
    onImportClick: () -> Unit = {},
    onFavoriteClick: (String) -> Unit = {},
    loadCover: suspend (String) -> File? = { null },
) {
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showSort by rememberSaveable { mutableStateOf(false) }
    BookWaveBottomSheet(visible = showSort, onDismissRequest = { showSort = false }) {
        ShelfSortOptions(state.sortOrder) { order ->
            onAction(ShelfUiAction.SetSortOrder(order))
            showSort = false
        }
    }
    BookWaveBottomSheet(visible = showFilters, onDismissRequest = { showFilters = false }) {
        ShelfFilterOptions(state.filters) { filters ->
            onAction(ShelfUiAction.SetFilters(filters))
            showFilters = false
        }
    }

    val listMode = state.layout == ShelfLayout.LIST
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (listMode) 1 else 2),
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.lastOpenedBook?.let { book ->
            item(key = "continue-heading", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.shelf_continue_reading),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            item(key = "continue-${book.id}", span = { GridItemSpan(maxLineSpan) }) {
                BookListItem(
                    title = book.title,
                    fileType = book.fileType,
                    author = book.author,
                    cover = rememberBookCover(book.id, loadCover),
                    lastPageIndex = book.lastPageIndex,
                    pageCount = book.pageCount,
                    epubProgress = book.epubProgress,
                    onOpen = { onContinueReading(book) },
                )
            }
        }

        item(key = "library-heading", span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.shelf_library),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onImportClick, enabled = !state.isImporting) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.shelf_import_pdf))
                }
                IconButton(onClick = { showSort = true }) {
                    Icon(painterResource(R.drawable.icon_shelf_sort), stringResource(R.string.shelf_sort))
                }
                IconButton(onClick = onToggleLayout) {
                    BookWaveIcon(
                        sourceType =
                        if (listMode)
                            ImageSourceType.PainterResource(R.drawable.icon_grid)
                        else ImageSourceType.PainterResource(R.drawable.icon_list),
                        contentDescription = stringResource(
                            if (listMode) R.string.shelf_show_grid else R.string.shelf_show_list
                        )
                    )
                }
            }
        }

        item(key = "library-search", span = { GridItemSpan(maxLineSpan) }) {
            ShelfSearchBar(
                query = query,
                filters = state.filters,
                onQuery = { onAction(ShelfUiAction.SetSearchQuery(it)) },
                onFilters = { onAction(ShelfUiAction.SetFilters(it)) },
                onOpenFilters = { showFilters = true },
            )
        }

        if (state.sortWriteFailed) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(stringResource(R.string.shelf_sort_error), color = MaterialTheme.colorScheme.error)
            }
        }

        if (state.layoutWriteFailed) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(stringResource(R.string.shelf_layout_error), color = MaterialTheme.colorScheme.error)
            }
        }

        if (state.isImporting) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (state.hasLoadError || state.importError != null || state.hasFavoriteError) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                val message = when {
                    state.hasFavoriteError -> R.string.favorite_error
                    state.importError == LibraryError.DUPLICATE -> R.string.shelf_duplicate_pdf
                    state.importError == LibraryError.INVALID_EPUB -> R.string.shelf_invalid_epub
                    state.importError == LibraryError.INVALID_PDF -> R.string.shelf_invalid_pdf
                    state.importError != null -> R.string.shelf_import_failed
                    else -> R.string.shelf_load_failed
                }
                Text(
                    text = stringResource(message),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }

        if (state.hasLoadError) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                TextButton(onClick = { onAction(ShelfUiAction.Retry) }) {
                    Text(stringResource(R.string.shelf_retry))
                }
            }
        }

        if (state.books.isEmpty() && !state.isImporting && !state.hasLoadError) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(if (state.hasNoMatches) R.string.shelf_no_matches else R.string.shelf_no_books),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }

        if (state.hasNoMatches && !state.hasLoadError && !state.isImporting) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                TextButton(onClick = {
                    onAction(ShelfUiAction.SetSearchQuery(""))
                    onAction(ShelfUiAction.SetFilters(ShelfFilters()))
                }) {
                    Text(stringResource(R.string.shelf_reset_search))
                }
            }
        }

        items(state.books, key = { it.id }) { book ->
            val cover = rememberBookCover(book.id, loadCover)
            val open = { onBookClick(book.id) }
            val toggleFavorite = { onFavoriteClick(book.id) }
            if (listMode) {
                BookListItem(
                    title = book.title,
                    fileType = book.fileType,
                    author = book.author,
                    cover = cover,
                    lastPageIndex = book.lastPageIndex,
                    pageCount = book.pageCount,
                    epubProgress = book.epubProgress,
                    onOpen = open,
                    onFavoriteClick = toggleFavorite,
                    isFavorite = book.isFavorite,
                )
            } else {
                BookCardItem(
                    title = book.title,
                    fileType = book.fileType,
                    author = book.author,
                    cover = cover,
                    lastPageIndex = book.lastPageIndex,
                    pageCount = book.pageCount,
                    epubProgress = book.epubProgress,
                    onOpen = open,
                    onFavoriteClick = toggleFavorite,
                    isFavorite = book.isFavorite,
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewScreen() = PreviewTheme() {
    ShelfScreen(
        onBackClick = {},
        content = {
            ShelfContent(
                state = ShelfUiState.fake()
            )
        }
    )
}

@PreviewLightDark
@Composable
private fun PreviewContent() = PreviewTheme() {
    ShelfContent(
        state = ShelfUiState.fake()
    )
}
