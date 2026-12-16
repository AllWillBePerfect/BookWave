package com.awbp.bookwave.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.awbp.bookwave.core.designsystem.model.AppBarAction
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme

@Composable
fun BookWaveScaffoldWrapper(
    title: String,
    onNavigationIconClick: (() -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
    actions: List<AppBarAction> = emptyList(),
    isLoading: Boolean = false,
    content: @Composable () -> Unit,
) {
    Scaffold(
        bottomBar = bottomBar,
        topBar = {
            BookWaveAppBar(
                title = title,
                onNavigationIconClick = onNavigationIconClick,
                actions = actions,
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            if (isLoading) {
                CircularProgressIndicator()
            } else {
                content()
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun BookWaveScaffoldWrapperPreview() = PreviewTheme {
    BookWaveScaffoldWrapper(
        title = "Shelf",
        onNavigationIconClick = {},
        actions = listOf(
            AppBarAction(title = "Settings", icon = Icons.Filled.Settings, action = {}),
        ),
    ) {
        Text("The Little Prince")
    }
}
