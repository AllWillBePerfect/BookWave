package com.awbp.bookwave.screens.shelf.widget

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.core.model.BookSortOrder
import com.awbp.bookwave.core.model.FileType
import com.awbp.bookwave.core.model.ReadingStatus
import com.awbp.bookwave.core.model.ShelfFilters

@Composable
internal fun ShelfSortOptions(order: BookSortOrder, onSelect: (BookSortOrder) -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp).padding(bottom = 24.dp),
    ) {
        Text(stringResource(R.string.shelf_sort), style = MaterialTheme.typography.headlineSmall)
        Column(Modifier.padding(top = 12.dp).selectableGroup()) {
            BookSortOrder.entries.forEach { option ->
                val label = when (option) {
                    BookSortOrder.NEWEST_FIRST -> R.string.shelf_newest
                    BookSortOrder.OLDEST_FIRST -> R.string.shelf_oldest
                    BookSortOrder.TITLE_ASC -> R.string.shelf_title_asc
                    BookSortOrder.TITLE_DESC -> R.string.shelf_title_desc
                    BookSortOrder.RECENTLY_OPENED -> R.string.shelf_recent
                    BookSortOrder.LEAST_RECENTLY_OPENED -> R.string.shelf_least_recent
                }
                Row(
                    Modifier.fillMaxWidth().selectable(
                        selected = order == option,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    ).heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    RadioButton(selected = order == option, onClick = null)
                    Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
internal fun ShelfFilterOptions(filters: ShelfFilters, onApply: (ShelfFilters) -> Unit) {
    var draft by rememberSaveable { mutableStateOf(filters) }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.shelf_filters), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.shelf_format), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (type in listOf(null) + FileType.entries) {
                FilterChip(
                    selected = draft.fileType == type,
                    onClick = { draft = draft.copy(fileType = type) },
                    label = { Text(type?.name ?: stringResource(R.string.shelf_all)) },
                )
            }
        }
        Text(stringResource(R.string.shelf_status), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (status in listOf(null) + ReadingStatus.entries) {
                FilterChip(
                    selected = draft.readingStatus == status,
                    onClick = { draft = draft.copy(readingStatus = status) },
                    label = { Text(stringResource(status?.label ?: R.string.shelf_all)) },
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().toggleable(
                value = draft.favoritesOnly,
                role = Role.Switch,
                onValueChange = { draft = draft.copy(favoritesOnly = it) },
            ).heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.shelf_favorites), Modifier.weight(1f))
            Switch(checked = draft.favoritesOnly, onCheckedChange = null)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { draft = ShelfFilters() }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.shelf_reset))
            }
            Button(onClick = { onApply(draft) }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.shelf_apply))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewSort() = PreviewTheme {
    ShelfSortOptions(BookSortOrder.NEWEST_FIRST) {}
}

@PreviewLightDark
@Composable
private fun PreviewFilters() = PreviewTheme {
    ShelfFilterOptions(ShelfFilters(fileType = FileType.EPUB, readingStatus = ReadingStatus.READING)) {}
}
