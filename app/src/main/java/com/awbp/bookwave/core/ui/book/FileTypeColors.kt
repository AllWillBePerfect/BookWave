package com.awbp.bookwave.core.ui.book

import androidx.compose.ui.graphics.Color
import com.awbp.bookwave.core.model.FileType

internal val FileType.background: Color
    get() = when (this) {
        FileType.PDF -> Color(0xFF412118)
        FileType.EPUB -> Color(0xFF29341F)
    }

internal val FileType.foreground: Color
    get() = when (this) {
        FileType.PDF -> Color(0xFFE59980)
        FileType.EPUB -> Color(0xFFAAC9AD)
    }
