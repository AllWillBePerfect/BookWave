package com.awbp.bookwave.screens.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.key
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.ui.book.rememberBookCover
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awbp.bookwave.core.designsystem.component.BookWaveScaffoldWrapper
import com.awbp.bookwave.core.designsystem.model.AppBarAction
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.screens.shelf.ShelfContent
import com.awbp.bookwave.screens.shelf.ShelfUiState

private val HomeTab.label: String
    get() = when (this) {
        HomeTab.Books -> "Книги"
        HomeTab.Audiobooks -> "Аудиокниги"
    }

private val HomeTab.icon: ImageVector
    get() = when (this) {
        HomeTab.Books -> Icons.AutoMirrored.Filled.List
        HomeTab.Audiobooks -> Icons.Filled.PlayArrow
    }

@Composable
fun HomeRoute(
    onOpenBook: (Book) -> Unit,
    booksContent: @Composable () -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val selectedTab by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreen(
        selectedTab = selectedTab,
        miniPlayer = {
            val player by viewModel.miniPlayer.collectAsStateWithLifecycle()
            player?.let { state ->
                key(state.bookId) {
                    SpeechMiniPlayer(
                        state = state,
                        cover = rememberBookCover(state.bookId, viewModel::cover),
                        onOpenBook = onOpenBook,
                        onToggle = { viewModel.onAction(HomeUiAction.TogglePlayback) },
                        onStop = { viewModel.onAction(HomeUiAction.StopPlayback) },
                    )
                }
            }
        },
        onTabSelected = { viewModel.onAction(HomeUiAction.SelectTab(it)) },
        onSettingsClick = onSettingsClick,
        booksContent = booksContent,
    )
}

@Composable
private fun HomeScreen(
    selectedTab: HomeTab,
    miniPlayer: @Composable () -> Unit = {},
    onTabSelected: (HomeTab) -> Unit,
    onSettingsClick: () -> Unit,
    booksContent: @Composable () -> Unit,
) {
    BookWaveScaffoldWrapper(
        title = selectedTab.label,
        bottomBar = {
            Column {
                miniPlayer()
                NavigationBar {
                    HomeTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { onTabSelected(tab) },
                            icon = { Icon(imageVector = tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
        actions = listOf(
            AppBarAction(
                title = "Настройки",
                icon = Icons.Filled.Settings,
                action = onSettingsClick,
            ),
        ),
    ) {
        when (selectedTab) {
            HomeTab.Books -> booksContent()
            HomeTab.Audiobooks -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text("Пока нет аудиокниг")
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview() = PreviewTheme {
    HomeScreen(
        selectedTab = HomeTab.Books,
        onTabSelected = {},
        onSettingsClick = {},
        booksContent = { ShelfContent(state = ShelfUiState.fake()) },
    )
}
