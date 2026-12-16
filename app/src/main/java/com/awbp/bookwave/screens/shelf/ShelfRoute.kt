package com.awbp.bookwave.screens.shelf

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import com.awbp.bookwave.screens.shelf.widget.rememberBookCover
import java.io.File
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awbp.bookwave.R
import com.awbp.bookwave.core.library.LibraryError
import com.awbp.bookwave.core.settings.ShelfLayout
import com.awbp.bookwave.core.ui.models.ImageSourceType
import com.awbp.bookwave.core.ui.widget.BookWaveIcon
import com.awbp.bookwave.core.ui.widget.BookWaveScaffoldWrapper
import com.awbp.bookwave.screens.shelf.widget.BookListItem
import com.awbp.bookwave.screens.shelf.widget.BookCardItem
import com.awbp.bookwave.ui.theme.PreviewTheme

@Composable
fun ShelfScreenRoute(
    onBookClick: (String) -> Unit,
    onContinueReading: (String) -> Unit,
    layout: ShelfLayout,
    onToggleLayout: () -> Unit,
    layoutWriteFailed: Boolean,
    viewModel: ShelfViewModel = hiltViewModel(),
    onBackClick: (() -> Unit)? = null,
) {
    ShelfScreen(onBackClick = onBackClick) {
        ShelfContentRoute(
            onBookClick = onBookClick,
            onContinueReading = onContinueReading,
            layout = layout,
            onToggleLayout = onToggleLayout,
            layoutWriteFailed = layoutWriteFailed,
            viewModel = viewModel,
        )
    }
}

@Composable
fun ShelfContentRoute(
    onBookClick: (String) -> Unit,
    onContinueReading: (String) -> Unit,
    layout: ShelfLayout,
    onToggleLayout: () -> Unit,
    layoutWriteFailed: Boolean,
    viewModel: ShelfViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val openPdf = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let(viewModel::importPdf)
    }

    ShelfContent(
        state = state,
        layout = layout,
        layoutWriteFailed = layoutWriteFailed,
        onToggleLayout = onToggleLayout,
        onImportClick = { openPdf.launch("application/pdf") },
        onBookClick = onBookClick,
        onContinueReading = onContinueReading,
        onFavoriteClick = viewModel::toggleFavorite,
        loadCover = viewModel::loadCover,
    )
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
    state: ShelfUiState,
    layout: ShelfLayout = ShelfLayout.GRID,
    layoutWriteFailed: Boolean = false,
    onToggleLayout: () -> Unit = {},
    onBookClick: (String) -> Unit = {},
    onContinueReading: (String) -> Unit = {},
    onImportClick: () -> Unit = {},
    onFavoriteClick: (String) -> Unit = {},
    loadCover: suspend (String) -> File? = { null },
) {
    val listMode = layout == ShelfLayout.LIST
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
                    author = book.author,
                    cover = rememberBookCover(book.id, loadCover),
                    lastPageIndex = book.lastPageIndex,
                    pageCount = book.pageCount,
                    onOpen = { onContinueReading(book.id) },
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

        if (layoutWriteFailed) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(stringResource(R.string.shelf_layout_error), color = MaterialTheme.colorScheme.error)
            }
        }

        if (state.isLoading || state.isImporting) {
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

        if (state.books.isEmpty() && !state.isLoading && !state.isImporting && !state.hasLoadError) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.shelf_no_books),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }

        items(state.books, key = { it.id }) { book ->
            val cover = rememberBookCover(book.id, loadCover)
            val open = { onBookClick(book.id) }
            val toggleFavorite = { onFavoriteClick(book.id) }
            if (listMode) {
                BookListItem(
                    title = book.title,
                    author = book.author,
                    cover = cover,
                    lastPageIndex = book.lastPageIndex,
                    pageCount = book.pageCount,
                    onOpen = open,
                    onFavoriteClick = toggleFavorite,
                    isFavorite = book.isFavorite,
                )
            } else {
                BookCardItem(
                    title = book.title,
                    author = book.author,
                    cover = cover,
                    lastPageIndex = book.lastPageIndex,
                    pageCount = book.pageCount,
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