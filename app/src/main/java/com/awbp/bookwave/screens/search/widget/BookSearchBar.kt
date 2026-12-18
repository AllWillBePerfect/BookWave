package com.awbp.bookwave.screens.search.widget

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.awbp.bookwave.core.model.FileType
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.core.model.ReadingStatus
import com.awbp.bookwave.core.model.ShelfFilters

@Composable
internal fun BookSearchBar(
    query: String,
    filters: ShelfFilters,
    onQuery: (String) -> Unit,
    onFilters: (ShelfFilters) -> Unit,
    onOpenFilters: () -> Unit,
    onBack: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    var requested by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!requested) {
            requester.requestFocus()
            requested = true
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth().focusRequester(requester),
            shape = MaterialTheme.shapes.extraLarge,
            singleLine = true,
            placeholder = { Text(stringResource(R.string.shelf_search), maxLines = 1) },
            leadingIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.search_back))
                }
            },
            trailingIcon = {
                Row {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQuery("") }) {
                            Icon(Icons.Default.Close, stringResource(R.string.shelf_clear))
                        }
                    }
                    IconButton(onClick = {
                        focus.clearFocus()
                        onOpenFilters()
                    }) {
                        Icon(
                            painterResource(R.drawable.icon_shelf_filter),
                            stringResource(R.string.shelf_filters),
                            tint = if (filters == ShelfFilters()) LocalContentColor.current
                                else MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = filters == ShelfFilters(),
                onClick = { onFilters(ShelfFilters()) },
                label = { Text(stringResource(R.string.shelf_all)) },
            )
            for (type in FileType.entries) {
                val selected = filters.fileType == type
                FilterChip(
                    selected = selected,
                    onClick = { onFilters(filters.copy(fileType = if (selected) null else type)) },
                    label = { Text(type.name) },
                )
            }
            FilterChip(
                selected = filters.favoritesOnly,
                onClick = { onFilters(filters.copy(favoritesOnly = !filters.favoritesOnly)) },
                label = { Text(stringResource(R.string.shelf_favorites)) },
            )
            for (status in listOf(ReadingStatus.READING, ReadingStatus.FINISHED, ReadingStatus.NOT_STARTED)) {
                val selected = filters.readingStatus == status
                FilterChip(
                    selected = selected,
                    onClick = { onFilters(filters.copy(readingStatus = if (selected) null else status)) },
                    label = { Text(stringResource(status.label)) },
                )
            }
        }
    }
}

internal val ReadingStatus.label: Int
    get() = when (this) {
        ReadingStatus.NOT_STARTED -> R.string.shelf_not_started
        ReadingStatus.READING -> R.string.shelf_reading
        ReadingStatus.FINISHED -> R.string.shelf_finished
    }

@PreviewLightDark
@Composable
private fun PreviewSearch() = PreviewTheme {
    BookSearchBar("Дюна", ShelfFilters(favoritesOnly = true), {}, {}, {}, {})
}
