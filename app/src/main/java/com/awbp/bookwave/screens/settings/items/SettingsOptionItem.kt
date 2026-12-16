package com.awbp.bookwave.screens.settings.items

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme

@Composable
fun <T> SettingsOptionItem(
    modifier: Modifier = Modifier,
    title: String,
    selected: Boolean,
    value: T,
    cornerShape: Shape = LocalSettingsItemShape.current,
    onClick: (T) -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(cornerShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .heightIn(min = 56.dp)
            .selectable(
                selected = selected,
                onClick = { onClick(value) },
                role = Role.RadioButton,
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(16.dp))
        Text(
            text = title
        )
    }
}

@PreviewLightDark
@Composable
private fun Previews() = PreviewTheme {
    SettingsOptionItem(
        title = "Пример",
        selected = true,
        value = 0,
        onClick = {}
    )
}
