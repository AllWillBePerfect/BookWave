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
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awbp.bookwave.R
import com.awbp.bookwave.core.library.LibraryError
import com.awbp.bookwave.core.ui.models.ImageSourceType
import com.awbp.bookwave.core.ui.widget.BookWaveIcon
import com.awbp.bookwave.core.ui.widget.BookWaveScaffoldWrapper
import com.awbp.bookwave.screens.shelf.widget.BookListItem
import com.awbp.bookwave.screens.shelf.widget.BookCardItem
import com.awbp.bookwave.ui.theme.PreviewTheme

@Composable
fun ShelfScreenRoute(
    onBookClick: (String) -> Unit,
    viewModel: ShelfViewModel = hiltViewModel(),
    onBackClick: (() -> Unit)? = null,
) {
    ShelfScreen(onBackClick = onBackClick) {
        ShelfContentRoute(onBookClick = onBookClick, viewModel = viewModel)
    }
}

@Composable
fun ShelfContentRoute(
    onBookClick: (String) -> Unit,
    viewModel: ShelfViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listMode by viewModel.listMode.collectAsStateWithLifecycle()
    val openPdf = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let(viewModel::importPdf)
    }

    ShelfContent(
        state = state,
        listMode = listMode,
        onToggleLayout = viewModel::toggleLayout,
        onImportClick = { openPdf.launch("application/pdf") },
        onBookClick = onBookClick,
        onDeleteClick = viewModel::deletePdf,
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
    listMode: Boolean = false,
    onToggleLayout: () -> Unit = {},
    onBookClick: (String) -> Unit = {},
    onImportClick: () -> Unit = {},
    onDeleteClick: (String) -> Unit = {},
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (listMode) 1 else 2),
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(onClick = onImportClick, enabled = !state.isImporting) {
                    Text(stringResource(R.string.shelf_import_pdf))
                }
                IconButton(onClick = onToggleLayout) {
                    BookWaveIcon(
                        sourceType =
                        if (listMode)
                            ImageSourceType.PainterResource(R.drawable.icon_grid)
                        else ImageSourceType.PainterResource(R.drawable.icon_list),
                        contentDescription = null
                    )
                }
            }
        }

        if (state.isLoading || state.isImporting) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (state.hasLoadError || state.importError != null || state.hasDeleteError) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                val message = when {
                    state.hasDeleteError -> R.string.shelf_delete_failed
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
            val open = { onBookClick(book.id) }
            val delete = { onDeleteClick(book.id) }
            val enabled = book.id !in state.deletingBookIds
            if (listMode) {
                BookListItem(book.title, onOpen = open, onDelete = delete, enabled = enabled)
            } else {
                BookCardItem(book.title, onOpen = open, onDelete = delete, enabled = enabled)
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