package com.awbp.bookwave.screens.settings.items

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme


@Composable
fun SettingsSectionItem(
    modifier: Modifier = Modifier,
    title: String
) {
    Text(
        modifier = modifier.padding(vertical = 8.dp),
        text = title,
        style = MaterialTheme.typography.titleMedium
    )
}

@PreviewLightDark
@Composable
private fun Preview() = PreviewTheme {
    SettingsSectionItem(
        title = "Секция"
    )
}
