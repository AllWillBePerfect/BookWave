package com.awbp.bookwave.core.widget.model

import androidx.compose.ui.graphics.vector.ImageVector

data class AppBarAction(
    val title: String,
    val icon: ImageVector,
    val action: () -> Unit
)
