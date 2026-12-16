package com.awbp.bookwave.screens.settings.items

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.core.designsystem.component.BookWaveIcon
import com.awbp.bookwave.core.designsystem.model.ImageSourceType
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.screens.settings.items.models.SettingsItemBehaviour

@Composable
fun SettingsPressItem(
    modifier: Modifier = Modifier,
    title: String,
    subTitle: String? = null,
    sourceType: ImageSourceType = ImageSourceType.Vector(Icons.Default.Settings),
    cornerShape: Shape = LocalSettingsItemShape.current,
    behaviour: SettingsItemBehaviour = SettingsItemBehaviour.Single {
    }
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(cornerShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { behaviour.onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        BookWaveIcon(
            modifier = Modifier
                .padding(end = 16.dp),
            sourceType = sourceType,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 16.dp)
        ) {
            Text(
                text = title,
            )
            subTitle?.let {
                Text(
                    modifier = Modifier.alpha(0.5f),
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

//        if (behaviour is SettingsItemBehaviour.Switch) {
            Switch(
                modifier = Modifier.
                then(
                    if (behaviour is SettingsItemBehaviour.Switch)
                        Modifier.alpha(1f)
                    else
                        Modifier.alpha(0f)
                ),
                checked = behaviour is SettingsItemBehaviour.Switch && behaviour.isEnable,
                onCheckedChange = {behaviour.onClick()}
            )
//        }

    }
}

private data class PreviewParams(
    val title: String,
    val subTitle: String?,
    val image: ImageVector
) {
    companion object {
        fun sample() = PreviewParams(
            title = "Настройки",
            subTitle = "Поднастройки",
            image = Icons.Default.Settings
        )
    }
}

private class PreviewProvider : PreviewParameterProvider<PreviewParams> {
    override val values: Sequence<PreviewParams>
        get() = sequenceOf(
            PreviewParams.sample(),
            PreviewParams.sample().copy(subTitle = null),
            PreviewParams.sample().copy(
                title = "Настройки " + "настройки ".repeat(4)
            ),
            PreviewParams.sample().copy(
                subTitle = "Поднастройки " + "поднастройки ".repeat(4)
            ),
            PreviewParams.sample().copy(
                title = "Нас " + "нас ".repeat(20)
            ),
            PreviewParams.sample().copy(
                subTitle = "Под " + "под ".repeat(20)
            ),
            PreviewParams.sample().copy(
                title = "Н " + "н ".repeat(60)
            ),
            PreviewParams.sample().copy(
                subTitle = "П" + "п".repeat(60)
            )
        )
}

@PreviewLightDark
@Composable
private fun Preview(
    @PreviewParameter(PreviewProvider::class) params: PreviewParams
) = PreviewTheme {
    SettingsPressItem(
        title = params.title,
        subTitle = params.subTitle,
        sourceType = ImageSourceType.Vector(params.image)
    )
}
