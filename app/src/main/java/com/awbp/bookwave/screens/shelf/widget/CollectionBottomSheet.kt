package com.awbp.bookwave.screens.shelf.widget

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.component.BookWaveBottomSheet
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.ui.book.BookCover
import com.awbp.bookwave.core.ui.book.BookListItem
import com.awbp.bookwave.core.ui.book.rememberBookCover
import com.awbp.bookwave.screens.shelf.CollectionAction
import com.awbp.bookwave.screens.shelf.CollectionDialog
import com.awbp.bookwave.screens.shelf.CollectionSheet
import com.awbp.bookwave.screens.shelf.CollectionsUiState
import java.io.File

@Composable
internal fun CollectionBottomSheet(
    state: CollectionsUiState,
    library: List<Book>,
    onAction: (CollectionAction) -> Unit,
    onBookClick: (String) -> Unit,
    loadCover: suspend (String) -> File?,
) {
    val sheet = state.sheet ?: return
    BookWaveBottomSheet(
        visible = true,
        onDismissRequest = { onAction(CollectionAction.Dismiss) },
    ) {
        when (sheet) {
            CollectionSheet.Create -> CreateCollection(state.saving, state.writeFailed, onAction)
            is CollectionSheet.Open -> CollectionBooks(
                sheet, library, state.saving, state.writeFailed, onAction, onBookClick, loadCover,
            )
        }
    }
}

@Composable
private fun CreateCollection(saving: Boolean, failed: Boolean, onAction: (CollectionAction) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val enabled = name.isNotBlank() && !saving
    fun submit() {
        if (enabled) onAction(CollectionAction.Create(name))
    }
    Column(
        Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.collection_new), style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.collection_name)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !saving,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
        )
        if (failed) Text(stringResource(R.string.collection_write_failed), color = MaterialTheme.colorScheme.error)
        Button(onClick = ::submit, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.collection_create))
        }
    }
}

@Composable
private fun CollectionBooks(
    sheet: CollectionSheet.Open,
    library: List<Book>,
    saving: Boolean,
    failed: Boolean,
    onAction: (CollectionAction) -> Unit,
    onBookClick: (String) -> Unit,
    loadCover: suspend (String) -> File?,
) {
    var menu by remember(sheet.id) { mutableStateOf(false) }
    sheet.dialog?.let { dialog ->
        CollectionActionDialog(dialog, sheet.name, saving, failed, onAction)
    }
    val members = sheet.books
    val selected = remember(members) { members.orEmpty().mapTo(hashSetOf()) { it.id } }
    val books = if (sheet.editing) library else members.orEmpty()
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                sheet.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            TextButton(
                enabled = !saving,
                onClick = { onAction(CollectionAction.ToggleEditing) },
            ) {
                Text(stringResource(if (sheet.editing) R.string.collection_done else R.string.collection_choose))
            }
            Box {
                IconButton(onClick = { menu = true }, enabled = !saving) {
                    Icon(Icons.Default.MoreVert, stringResource(R.string.collection_menu))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.collection_rename)) },
                        onClick = {
                            menu = false
                            onAction(CollectionAction.SetDialog(CollectionDialog.Rename))
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.collection_delete), color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menu = false
                            onAction(CollectionAction.SetDialog(CollectionDialog.Delete))
                        },
                    )
                }
            }
        }
        if (failed && sheet.dialog == null) Text(stringResource(R.string.collection_write_failed), color = MaterialTheme.colorScheme.error)
        when {
            sheet.loadFailed -> CollectionLoadError { onAction(CollectionAction.Retry) }
            members == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
            books.isEmpty() -> Text(
                stringResource(if (library.isEmpty()) R.string.collection_import_first else R.string.collection_empty),
                modifier = Modifier.padding(vertical = 24.dp),
            )
            else -> key(sheet.editing) {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(books, key = { it.id }) { book ->
                        val cover = rememberBookCover(book.id, loadCover)
                        if (sheet.editing) {
                            val checked = book.id in selected
                            ListItem(
                                modifier = Modifier.toggleable(
                                    value = checked,
                                    enabled = !saving,
                                    role = Role.Checkbox,
                                    onValueChange = { onAction(CollectionAction.SetMembership(book.id, it)) },
                                ),
                                headlineContent = { Text(book.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                                leadingContent = { BookCover(book.title, cover, book.fileType, Modifier.size(36.dp, 54.dp), book.author) },
                                trailingContent = { Checkbox(checked, onCheckedChange = null) },
                            )
                        } else {
                            BookListItem(
                                title = book.title, author = book.author, cover = cover, fileType = book.fileType,
                                lastPageIndex = book.lastPageIndex, pageCount = book.pageCount,
                                epubProgress = book.epubProgress, onOpen = { onBookClick(book.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionActionDialog(
    dialog: CollectionDialog,
    name: String,
    saving: Boolean,
    failed: Boolean,
    onAction: (CollectionAction) -> Unit,
) {
    val deleting = dialog == CollectionDialog.Delete
    var draft by rememberSaveable(name) { mutableStateOf(name) }
    val canSubmit = !saving && (deleting || (draft.isNotBlank() && draft.trim() != name))
    fun dismiss() {
        if (!saving) onAction(CollectionAction.SetDialog(null))
    }
    fun submit() {
        if (canSubmit) onAction(if (deleting) CollectionAction.Delete else CollectionAction.Rename(draft))
    }
    AlertDialog(
        onDismissRequest = ::dismiss,
        title = {
            Text(
                if (deleting) stringResource(R.string.collection_delete_question, name)
                else stringResource(R.string.collection_rename),
                maxLines = 3, overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (deleting) {
                    Text(stringResource(R.string.collection_keep_books))
                } else {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = { Text(stringResource(R.string.collection_name)) },
                        singleLine = true,
                        enabled = !saving,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                    )
                }
                if (failed) Text(stringResource(R.string.collection_write_failed), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSubmit,
                onClick = ::submit,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (deleting) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                ),
            ) {
                Text(stringResource(if (deleting) R.string.collection_confirm_delete else R.string.collection_save))
            }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = ::dismiss) { Text(stringResource(R.string.collection_cancel)) }
        },
    )
}

@PreviewLightDark
@Composable
private fun PreviewCreateCollection() = PreviewTheme {
    CreateCollection(saving = false, failed = false) {}
}
