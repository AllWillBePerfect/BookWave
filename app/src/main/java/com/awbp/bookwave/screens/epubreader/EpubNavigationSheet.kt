package com.awbp.bookwave.screens.epubreader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.component.BookWaveBottomSheet
import kotlin.math.roundToInt
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication

data class EpubBookmark(val json: String, val locator: Locator)

data class EpubBookmarkState(
    val items: List<EpubBookmark> = emptyList(),
    val failed: Boolean = false,
    val loading: Boolean = false,
)

internal enum class EpubPanel(val title: Int) {
    Chapters(R.string.epub_chapters),
    Bookmarks(R.string.epub_bookmarks),
}

internal data class Chapter(val link: Link, val depth: Int)

internal fun Publication.chapters(): List<Chapter> = buildList {
    fun appendLinks(links: List<Link>, depth: Int) {
        for (link in links) {
            add(Chapter(link, depth))
            appendLinks(link.children, depth + 1)
        }
    }
    appendLinks(tableOfContents.ifEmpty { readingOrder }, 0)
}

@Composable
internal fun EpubNavigationSheet(
    panel: EpubPanel,
    publication: Publication,
    current: Locator?,
    bookmarks: EpubBookmarkState,
    writeFailed: Boolean,
    onAdd: () -> Unit,
    onRemove: (EpubBookmark) -> Unit,
    onChapter: (Link) -> Boolean,
    onBookmark: (Locator) -> Boolean,
    onDismiss: () -> Unit,
) {
    val chapters = remember(publication) { publication.chapters() }
    var jumpFailed by remember(panel) { mutableStateOf(false) }
    fun finishJump(success: Boolean) {
        if (success) onDismiss() else jumpFailed = true
    }
    BookWaveBottomSheet(visible = true, onDismissRequest = onDismiss) {
        Text(
            stringResource(panel.title),
            Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleLarge,
        )
        if (jumpFailed) {
            Text(stringResource(R.string.epub_jump_failed), Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.error)
        }
        if (panel == EpubPanel.Chapters) {
            LazyColumn {
                itemsIndexed(chapters) { index, chapter ->
                    ListItem(
                        modifier = Modifier.clickable { finishJump(onChapter(chapter.link)) },
                        headlineContent = {
                            Text(
                                chapter.link.title?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.epub_section, index + 1),
                                Modifier.padding(start = (chapter.depth.coerceAtMost(5) * 16).dp),
                            )
                        },
                    )
                }
            }
        } else {
            val saved = bookmarks.items.any { it.locator == current }
            TextButton(
                onClick = onAdd,
                enabled = current != null && !saved && !bookmarks.loading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(if (saved) R.string.epub_saved else R.string.epub_add))
            }
            if (bookmarks.failed || writeFailed) {
                Text(stringResource(R.string.epub_bookmark_error), Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.error)
            }
            if (bookmarks.loading) {
                CircularProgressIndicator(Modifier.padding(16.dp))
            } else if (bookmarks.items.isEmpty() && !bookmarks.failed) {
                Text(stringResource(R.string.epub_empty), Modifier.padding(20.dp))
            }
            LazyColumn {
                items(bookmarks.items, key = { it.json }) { item ->
                    val location = item.locator
                    ListItem(
                        modifier = Modifier.clickable { finishJump(onBookmark(location)) },
                        headlineContent = {
                            Text(location.title?.takeIf { it.isNotBlank() }
                                ?: location.href.toString().substringAfterLast('/'))
                        },
                        supportingContent = {
                            location.locations.totalProgression?.let {
                                Text("${(it * 100).roundToInt()}%")
                            }
                        },
                        trailingContent = {
                            IconButton(onClick = { onRemove(item) }) {
                                Icon(Icons.Default.Delete, stringResource(R.string.epub_remove))
                            }
                        },
                    )
                }
            }
        }
    }
}