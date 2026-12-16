package com.awbp.bookwave.core.designsystem.model

import androidx.compose.ui.graphics.vector.ImageVector

sealed interface ImageSourceType {
    data class Vector(
        val imageVector: ImageVector
    ) : ImageSourceType

    data class PainterResource(
        val res: Int
    ) : ImageSourceType
}
