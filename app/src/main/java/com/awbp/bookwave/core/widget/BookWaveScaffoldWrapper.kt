package com.awbp.bookwave.core.widget

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.awbp.bookwave.ui.theme.PreviewTheme

@Composable
fun BookWaveScaffoldWrapper(
    title: String,
    onNavigationIconClick: (() -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Scaffold(
        bottomBar = bottomBar,
        topBar = {
            BookWaveAppBar(
                title = title,
                onNavigationIconClick = onNavigationIconClick,
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            content()
        }
    }
}

@PreviewLightDark
@Composable
private fun BookWaveScaffoldWrapperPreview() = PreviewTheme {
    BookWaveScaffoldWrapper(
        title = "Shelf",
        onNavigationIconClick = {},
    ) {
        Text("The Little Prince")
    }
}
