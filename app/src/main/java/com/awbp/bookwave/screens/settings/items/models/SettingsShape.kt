package com.awbp.bookwave.screens.settings.items.models

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

object SettingsShape {
    private val dp = 12.dp
    val SINGLE = RoundedCornerShape(dp)
    val TOP = RoundedCornerShape(topStart = dp, topEnd = dp)
    val BOTTOM = RoundedCornerShape(bottomStart = dp, bottomEnd = dp)
    val MIDDLE = RoundedCornerShape(0.dp)

    fun forIndex(index: Int, count: Int): Shape = when {
        count == 1 -> SINGLE
        index == 0 -> TOP
        index == count - 1 -> BOTTOM
        else -> MIDDLE
    }
}