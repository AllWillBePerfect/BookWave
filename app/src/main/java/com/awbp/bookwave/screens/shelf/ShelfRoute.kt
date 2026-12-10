package com.awbp.bookwave.screens.shelf

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awbp.bookwave.core.widget.BookWaveScaffoldWrapper
import com.awbp.bookwave.ui.theme.PreviewTheme

@Composable
fun ShelfScreenRoute(
    viewModel: ShelfViewModel = hiltViewModel(),
    onBackClick: (() -> Unit)? = null,
) {
    ShelfScreen(onBackClick = onBackClick) {
        ShelfContentRoute(viewModel = viewModel)
    }
}

@Composable
fun ShelfContentRoute(
    viewModel: ShelfViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ShelfContent(
        state = state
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
    state: ShelfUiState
) {
    LazyColumn(modifier = Modifier) {
        items(state.list) { item ->
            ListItem(
                headlineContent = {
                    Text(
                        text = item
                    )
                }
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