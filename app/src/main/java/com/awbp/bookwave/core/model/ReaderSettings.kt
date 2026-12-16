package com.awbp.bookwave.core.model

enum class PageTheme { SYSTEM, LIGHT, DARK, SEPIA, OLED }

enum class ReadingMode { VERTICAL, HORIZONTAL, SPREAD }

data class ReaderSettings(
    val theme: PageTheme = PageTheme.SYSTEM,
    val brightness: Float? = null,
    val keepScreenOn: Boolean = false,
    val startFullscreen: Boolean = false,
    val readingMode: ReadingMode = ReadingMode.VERTICAL,
    val pageSpacingDp: Int = 8,
)
