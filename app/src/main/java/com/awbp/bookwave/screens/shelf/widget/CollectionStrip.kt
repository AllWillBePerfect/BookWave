package com.awbp.bookwave.screens.shelf.widget

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.BookCollection
import com.awbp.bookwave.core.model.FileType
import com.awbp.bookwave.core.ui.book.BookCover
import com.awbp.bookwave.core.ui.book.rememberBookCover
import java.io.File
import com.awbp.bookwave.screens.shelf.CollectionAction
import com.awbp.bookwave.screens.shelf.CollectionsUiState

@Composable
internal fun CollectionStrip(
    state: CollectionsUiState,
    onAction: (CollectionAction) -> Unit,
    library: List<Book> = emptyList(),
    loadCover: suspend (String) -> File? = { null },
) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.collections_title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
            )
            TextButton(onClick = { onAction(CollectionAction.New) }) {
                Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.collection_create))
            }
        }
        if (state.loadFailed) {
            CollectionLoadError { onAction(CollectionAction.Retry) }
        } else if (state.collections.isNotEmpty()) {
            val byId = remember(library) { library.associateBy { it.id } }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.collections, key = { it.id }) { item ->
                    Card(
                        onClick = { onAction(CollectionAction.Open(item)) },
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    ) {
                        Column(Modifier.width(156.dp).padding(14.dp)) {
                            CollectionCovers(item.coverBookIds.mapNotNull(byId::get), loadCover)
                            Spacer(Modifier.height(12.dp))
                            Text(item.name, style = MaterialTheme.typography.titleMedium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                pluralStringResource(R.plurals.collection_count, item.bookCount, item.bookCount),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionCovers(books: List<Book>, loadCover: suspend (String) -> File?) {
    Box(
        modifier = Modifier.fillMaxWidth().height(72.dp).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        if (books.isEmpty()) {
            Icon(painterResource(R.drawable.icon_book), null, Modifier.size(36.dp))
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                books.take(4).forEach { book ->
                    key(book.id) {
                        val cover = rememberBookCover(book.id, loadCover)
                        Surface(
                            modifier = Modifier.size(39.dp, 60.dp),
                            shape = RoundedCornerShape(3.dp),
                            shadowElevation = 3.dp,
                        ) {
                            BookCover(book.title, cover, book.fileType, Modifier.fillMaxSize(), book.author)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CollectionLoadError(onRetry: () -> Unit) {
    Text(stringResource(R.string.collection_load_failed), color = MaterialTheme.colorScheme.error)
    TextButton(onClick = onRetry) { Text(stringResource(R.string.shelf_retry)) }
}

@PreviewLightDark
@Composable
private fun PreviewCollections() = PreviewTheme {
    val books = listOf(
        Book("a", "Дюна"), Book("b", "Солярис", fileType = FileType.EPUB),
        Book("c", "Марс"), Book("d", "Земля", fileType = FileType.EPUB),
    )
    CollectionStrip(
        state = CollectionsUiState(collections = listOf(
            BookCollection("1", "Фантастика", 0, 0, 12, books.map { it.id }),
            BookCollection("2", "В дорогу", 0, 0, 0),
        )),
        onAction = {},
        library = books,
    )
}
