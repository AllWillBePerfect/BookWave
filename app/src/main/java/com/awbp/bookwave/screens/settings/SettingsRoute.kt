package com.awbp.bookwave.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.awbp.bookwave.core.widget.BookWaveScaffoldWrapper
import com.awbp.bookwave.ui.theme.PreviewTheme

@Composable
fun SettingsRoute(
    onBackClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    SettingsScreen(onBackClick = onBackClick)
}

@Composable
private fun SettingsScreen(
    onBackClick: () -> Unit,
) {
    BookWaveScaffoldWrapper(
        title = "Настройки",
        onNavigationIconClick = onBackClick,
    ) {}
}

@PreviewLightDark
@Composable
private fun Preview() = PreviewTheme {
    SettingsScreen(onBackClick = {})
}
