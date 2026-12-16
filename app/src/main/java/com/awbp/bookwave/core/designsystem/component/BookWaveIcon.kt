package com.awbp.bookwave.core.designsystem.component

import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.awbp.bookwave.core.designsystem.model.ImageSourceType


@Composable
fun BookWaveIcon(
    sourceType: ImageSourceType,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    when (sourceType) {
        is ImageSourceType.PainterResource -> {
            Icon(
                painter = painterResource(sourceType.res),
                contentDescription = contentDescription,
                modifier = modifier,
                tint = tint,
            )
        }
        is ImageSourceType.Vector -> {
            Icon(
                imageVector = sourceType.imageVector,
                contentDescription = contentDescription,
                modifier = modifier,
                tint = tint,
            )
        }
    }
}
