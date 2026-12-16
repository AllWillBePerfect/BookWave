package com.awbp.bookwave.core.designsystem.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.awbp.bookwave.core.designsystem.model.AppBarAction
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookWaveAppBar(
    title: String,
    onNavigationIconClick: (() -> Unit)? = null,
    actions: List<AppBarAction> = emptyList()
) {
    CenterAlignedTopAppBar(
        title = {
            Text(
                text = title
            )
        },
        navigationIcon = {
            onNavigationIconClick?.let {
                IconButton(onClick = it) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                }
            }
        },
        actions = {
            for (item in actions) {
                IconButton(
                    onClick = item.action
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                    )
                }
            }
        }
    )
}

private data class AppBarPreviewParams(
    val title: String,
    val showBackButton: Boolean = false,
    val darkTheme: Boolean = false,
    val actions: List<AppBarAction> = emptyList(),
)

private class AppBarPreviewProvider : PreviewParameterProvider<AppBarPreviewParams> {
    override val values = sequenceOf(
        AppBarPreviewParams(title = "Title"),
        AppBarPreviewParams(title = "Hello", darkTheme = true),
        AppBarPreviewParams(title = "Settings", showBackButton = true),
        AppBarPreviewParams(title = "Settings", showBackButton = true, darkTheme = true),
        AppBarPreviewParams(
            title = "Shelf",
            actions = listOf(
                AppBarAction(title = "Settings", icon = Icons.Filled.Settings, action = {}),
            ),
        ),
        AppBarPreviewParams(
            title = "Shelf",
            actions = listOf(
                AppBarAction(title = "Settings", icon = Icons.Filled.Settings, action = {}),
            ),
            darkTheme = true
        ),
    )
}

@Composable
@Preview
private fun Preview(
    @PreviewParameter(AppBarPreviewProvider::class) params: AppBarPreviewParams,
) {
    PreviewTheme(darkTheme = params.darkTheme) {
        BookWaveAppBar(
            title = params.title,
            onNavigationIconClick = if (params.showBackButton) ({}) else null,
            actions = params.actions,
        )
    }
}
