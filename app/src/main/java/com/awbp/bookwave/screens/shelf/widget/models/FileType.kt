package com.awbp.bookwave.screens.shelf.widget.models

import androidx.compose.ui.graphics.Color

enum class FileType(val background: Color, val foreground: Color) {
    PDF(Color(0xFF412118), Color(0xFFE59980)),
    EPUB(Color(0xFF29341F), Color(0xFFAAC9AD)),
}
