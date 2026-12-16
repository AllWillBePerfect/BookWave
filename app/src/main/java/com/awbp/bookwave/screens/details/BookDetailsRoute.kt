package com.awbp.bookwave.screens.details

import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awbp.bookwave.R
import com.awbp.bookwave.core.library.BookDetails
import com.awbp.bookwave.core.library.LocalBook
import com.awbp.bookwave.core.ui.widget.BookWaveScaffoldWrapper
import com.awbp.bookwave.screens.shelf.widget.BookCover
import com.awbp.bookwave.screens.shelf.widget.BookProgress
import com.awbp.bookwave.screens.shelf.widget.FavoriteButton
import com.awbp.bookwave.screens.shelf.widget.FileTypeBadge
import com.awbp.bookwave.screens.shelf.widget.models.FileType
import com.awbp.bookwave.screens.shelf.widget.rememberBookCover
import com.awbp.bookwave.ui.theme.PreviewTheme
import java.text.DateFormat
import java.util.Date

@Composable
fun BookDetailsRoute(
    onBackClick: () -> Unit,
    onRead: (String) -> Unit,
    onTryReader: (String) -> Unit,
    viewModel: BookDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.deleted) {
        if (state.deleted) onBackClick()
    }
    BookDetailsScreen(
        state = state,
        cover = state.details?.let { rememberBookCover(it.book.id, viewModel::loadCover) },
        onBackClick = onBackClick,
        onRead = onRead,
        onTryReader = onTryReader,
        onFavorite = viewModel::toggleFavorite,
        onDelete = viewModel::delete,
    )
}

@Composable
private fun BookDetailsScreen(
    state: BookDetailsUiState,
    cover: Painter?,
    onBackClick: () -> Unit,
    onRead: (String) -> Unit,
    onTryReader: (String) -> Unit,
    onFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    BookWaveScaffoldWrapper(
        title = stringResource(R.string.details_title),
        onNavigationIconClick = onBackClick,
    ) {
        val details = state.details
        if (details == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (state.loading) CircularProgressIndicator()
                else Text(stringResource(R.string.details_unavailable))
            }
            return@BookWaveScaffoldWrapper
        }
        val book = details.book
        var confirmDelete by rememberSaveable(book.id) { mutableStateOf(false) }
        val enabled = !state.deleting && !state.deleted
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BookCover(book.title, cover, FileType.PDF, Modifier.size(154.dp, 220.dp))
            Text(
                book.title, modifier = Modifier.padding(top = 20.dp),
                style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,
            )
            if (!book.author.isNullOrBlank()) {
                Text(
                    book.author, modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(16.dp))
            BookProgress(book.lastPageIndex, book.pageCount)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onRead(book.id) }, enabled = enabled,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(stringResource(
                        if (book.lastOpenedAt == null) R.string.details_read
                        else R.string.shelf_continue_reading
                    ))
                }
                FavoriteButton(book.title, book.isFavorite, onFavorite, enabled)
            }
            OutlinedButton(
                onClick = { onTryReader(book.id) },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            ) {
                Text("Попробовать новую читалку")
            }
            if (state.favoriteFailed) {
                Text(stringResource(R.string.favorite_error), color = MaterialTheme.colorScheme.error)
            }
            BookInfo(details)
            if (!details.description.isNullOrBlank()) {
                Text(
                    stringResource(R.string.details_description),
                    Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(details.description, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium)
            }
            if (state.deleteFailed) {
                Text(stringResource(R.string.shelf_delete_failed), color = MaterialTheme.colorScheme.error)
            }
            TextButton(
                onClick = { confirmDelete = true },
                enabled = enabled,
                modifier = Modifier.padding(top = 16.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.details_delete))
            }
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text(stringResource(R.string.shelf_delete_book, book.title)) },
                text = { Text(stringResource(R.string.details_delete_message)) },
                confirmButton = {
                    TextButton(onClick = { confirmDelete = false; onDelete() }) {
                        Text(stringResource(R.string.details_confirm), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) {
                        Text(stringResource(android.R.string.cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun BookInfo(details: BookDetails) {
    val date = DateFormat.getDateInstance(DateFormat.MEDIUM)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FileTypeBadge(FileType.PDF)
            details.book.pageCount?.let { InfoRow(R.string.details_pages, it.toString()) }
            InfoRow(R.string.details_size, Formatter.formatShortFileSize(LocalContext.current, details.fileSize))
            InfoRow(R.string.details_added, date.format(Date(details.addedAt)))
            details.book.lastOpenedAt?.let { InfoRow(R.string.details_opened, date.format(Date(it))) }
        }
    }
}

@Composable
private fun InfoRow(label: Int, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(label), Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.labelLarge)
    }
}

@PreviewLightDark
@Composable
private fun Preview() = PreviewTheme {
    BookDetailsScreen(
        state = BookDetailsUiState(
            details = BookDetails(
                book = LocalBook("preview", "Дюна", "Фрэнк Герберт", 349, 156, 1750000000000L, true),
                description = "История Пола Атрейдеса на планете Арракис.",
                fileSize = 5242880,
                addedAt = 1749000000000L,
            ),
            loading = false,
        ),
        cover = null, onBackClick = {}, onRead = {}, onTryReader = {}, onFavorite = {}, onDelete = {},
    )
}
