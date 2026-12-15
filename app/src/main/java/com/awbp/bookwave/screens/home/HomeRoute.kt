package com.awbp.bookwave.screens.home

import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.awbp.bookwave.core.ui.widget.BookWaveScaffoldWrapper
import com.awbp.bookwave.core.ui.widget.model.AppBarAction
import com.awbp.bookwave.screens.shelf.ShelfContent
import com.awbp.bookwave.screens.shelf.ShelfContentRoute
import com.awbp.bookwave.screens.shelf.ShelfUiState
import com.awbp.bookwave.ui.theme.PreviewTheme

private enum class HomeTab(val label: String, val icon: ImageVector) {
    Books("Книги", Icons.AutoMirrored.Filled.List),
    Audiobooks("Аудиокниги", Icons.Filled.PlayArrow),
}

@Composable
fun HomeRoute(
    onBookClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.Books) }

    HomeScreen(
        selectedTab = selectedTab,
        onTabSelected = { selectedTab = it },
        onSettingsClick = onSettingsClick,
        booksContent = { ShelfContentRoute(onBookClick = onBookClick) },
    )
}

@Composable
private fun HomeScreen(
    selectedTab: HomeTab,
    onTabSelected: (HomeTab) -> Unit,
    onSettingsClick: () -> Unit,
    booksContent: @Composable () -> Unit,
) {
    BookWaveScaffoldWrapper(
        title = selectedTab.label,
        bottomBar = {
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
