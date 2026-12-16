package com.awbp.bookwave.screens.pdfreader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.component.BookWaveBottomSheet
import com.awbp.bookwave.core.model.PdfBookmark

@Composable
internal fun BookmarkControls(
    page: Int,
    pageCount: Int,
    state: BookmarksUiState,
    onAction: (BookmarksUiAction) -> Unit,
    onSeek: (Int) -> Unit,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    var deleting by rememberSaveable { mutableStateOf<Int?>(null) }
    val current = state.items.firstOrNull { it.page == page }
    fun remove(item: PdfBookmark) {
        if (item.note.isBlank()) onAction(BookmarksUiAction.Remove(item.page))
        else deleting = item.page
    }

    IconToggleButton(
        checked = current != null,
        enabled = !state.loading && !state.loadFailed && !state.saving,
        onCheckedChange = {
            if (current == null) onAction(BookmarksUiAction.Add(page)) else remove(current)
        },
    ) {
        Icon(
            painterResource(if (current == null) R.drawable.icon_bookmark_outline else R.drawable.icon_bookmark),
            contentDescription = if (current == null) "Добавить закладку" else "Убрать закладку",
        )
    }
    IconButton(onClick = { visible = true }) {
        Icon(Icons.AutoMirrored.Filled.List, "Закладки книги")
    }

    BookWaveBottomSheet(visible = visible, onDismissRequest = { visible = false }) {
        Text("Закладки", Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleLarge)
        if (state.writeFailed) {
            Text("Не удалось сохранить изменения", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error)
        }
        when {
            state.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            state.loadFailed -> Text("Не удалось загрузить закладки", Modifier.padding(20.dp))
            state.items.isEmpty() -> Text("Нажмите на значок закладки в верхней панели, чтобы сохранить страницу.",
                Modifier.padding(20.dp))
            else -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 480.dp)) {
                items(state.items, key = { it.page }) { item ->
                    ListItem(
                        modifier = Modifier.clickable(enabled = item.page in 0 until pageCount) {
                            visible = false
                            onSeek(item.page)
                        },
                        headlineContent = { Text("Страница ${item.page + 1}") },
                        supportingContent = if (item.note.isEmpty()) null else {
                            { Text(item.note, maxLines = 3, overflow = TextOverflow.Ellipsis) }
                        },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { editing = item.page }, enabled = !state.saving) {
                                    Icon(Icons.Default.Edit, "Заметка к странице ${item.page + 1}")
                                }
                                IconButton(onClick = { remove(item) }, enabled = !state.saving) {
                                    Icon(Icons.Default.Delete, "Удалить закладку страницы ${item.page + 1}")
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    state.items.firstOrNull { it.page == editing }?.let { item ->
        var note by rememberSaveable(item.page) { mutableStateOf(item.note) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Заметка · стр. ${item.page + 1}") },
            text = {
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text("Заметка") }, minLines = 3, maxLines = 6,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onAction(BookmarksUiAction.SaveNote(item.page, note))
                    editing = null
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Отмена") } },
        )
    }
    deleting?.let { index ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Удалить закладку на странице ${index + 1}?") },
            text = { Text("Заметка тоже будет удалена.") },
            confirmButton = {
                TextButton(onClick = {
                    onAction(BookmarksUiAction.Remove(index))
                    deleting = null
                }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Отмена") } },
        )
    }
}
