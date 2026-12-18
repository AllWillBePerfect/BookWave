package com.awbp.bookwave.screens.shelf.widget

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.core.model.BookSortOrder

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

@PreviewLightDark
@Composable
private fun PreviewSort() = PreviewTheme {
    ShelfSortOptions(BookSortOrder.NEWEST_FIRST) {}
}
