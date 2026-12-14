package com.awbp.bookwave.screens.shelf

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.awbp.bookwave.core.widget.BookWaveScaffoldWrapper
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
    val openPdf = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let(viewModel::importPdf)
    }

    ShelfContent(
        state = state,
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
    onBookClick: (String) -> Unit = {},
    onImportClick: () -> Unit = {},
    onDeleteClick: (String) -> Unit = {},
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        item {
            Button(
                onClick = onImportClick,
                enabled = !state.isImporting,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(stringResource(R.string.shelf_import_pdf))
            }
        }

        if (state.isLoading || state.isImporting) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                )
            }
        }

        if (state.hasLoadError || state.importError != null || state.hasDeleteError) {
            item {
                val message = when {
                    state.hasDeleteError -> R.string.shelf_delete_failed
                    state.importError == LibraryError.INVALID_PDF -> R.string.shelf_invalid_pdf
                    state.importError != null -> R.string.shelf_import_failed
                    else -> R.string.shelf_load_failed
                }
                Text(
                    text = stringResource(message),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        if (state.books.isEmpty() && !state.isLoading && !state.isImporting && !state.hasLoadError) {
            item {
                Text(
                    text = stringResource(R.string.shelf_no_books),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        items(state.books, key = { it.id }) { book ->
            ListItem(
                modifier = Modifier.clickable(enabled = book.id !in state.deletingBookIds) {
                    onBookClick(book.id)
                },
                headlineContent = { Text(book.title) },
                trailingContent = {
                    IconButton(
                        onClick = { onDeleteClick(book.id) },
                        enabled = book.id !in state.deletingBookIds,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.shelf_delete_book, book.title),
                        )
                    }
                },
            )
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