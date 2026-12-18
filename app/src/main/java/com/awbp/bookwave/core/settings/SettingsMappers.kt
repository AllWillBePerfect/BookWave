package com.awbp.bookwave.core.settings

import com.awbp.bookwave.core.model.BookSortOrder
import com.awbp.bookwave.core.model.PageTheme
import com.awbp.bookwave.core.model.ReaderSettings
import com.awbp.bookwave.core.model.ReadingMode
import com.awbp.bookwave.core.model.ShelfLayout
import com.awbp.bookwave.core.model.ThemeMode
import com.awbp.bookwave.core.model.UserSettings as AppSettings
import com.awbp.bookwave.core.settings.ReaderPreferences.PageTheme as ProtoPageTheme
import com.awbp.bookwave.core.settings.ReaderPreferences.ReadingMode as ProtoReadingMode
import com.awbp.bookwave.core.settings.UserSettings.ThemeMode as ProtoThemeMode

internal fun UserSettings.asExternalModel() = AppSettings(
    themeMode = when (themeMode) {
        ProtoThemeMode.THEME_MODE_LIGHT -> ThemeMode.LIGHT
        ProtoThemeMode.THEME_MODE_DARK -> ThemeMode.DARK
        else -> ThemeMode.SYSTEM
    },
    isOledMode = isOledMode,
    useDocumentCovers = useDocumentCovers,
    isDynamicColor = dynamicColorEnabled,
    bookSortOrder = BookSortOrder.entries.firstOrNull { it.name == bookSortOrder.name }
        ?: BookSortOrder.NEWEST_FIRST,
    shelfLayout = when (shelfLayout) {
        UserSettings.ShelfLayout.SHELF_LAYOUT_LIST -> ShelfLayout.LIST
        else -> ShelfLayout.GRID
    },
)

internal fun BookSortOrder.asProto(): UserSettings.BookSortOrder = UserSettings.BookSortOrder.valueOf(name)

internal fun ThemeMode.asProto(): ProtoThemeMode = when (this) {
    ThemeMode.SYSTEM -> ProtoThemeMode.THEME_MODE_SYSTEM
    ThemeMode.LIGHT -> ProtoThemeMode.THEME_MODE_LIGHT
    ThemeMode.DARK -> ProtoThemeMode.THEME_MODE_DARK
}

internal fun ReaderPreferences.asExternalModel() = ReaderSettings(
    theme = PageTheme.entries.firstOrNull { it.name == theme.name } ?: PageTheme.SYSTEM,
    brightness = brightness.takeIf { hasBrightness() && it.isFinite() }?.coerceIn(0.01f, 1f),
    keepScreenOn = keepScreenOn,
    startFullscreen = startFullscreen,
    readingMode = ReadingMode.entries.firstOrNull { it.name == readingMode.name } ?: ReadingMode.VERTICAL,
    pageSpacingDp = if (hasPageSpacingDp()) pageSpacingDp.coerceIn(0, 32) else ReaderSettings().pageSpacingDp,
)

internal fun ReaderSettings.asProto(current: ReaderPreferences): ReaderPreferences =
    current.toBuilder().apply {
        theme = ProtoPageTheme.valueOf(this@asProto.theme.name)
        val level = this@asProto.brightness
        if (level == null || !level.isFinite()) clearBrightness()
        else brightness = level.coerceIn(0.01f, 1f)
        keepScreenOn = this@asProto.keepScreenOn
        startFullscreen = this@asProto.startFullscreen
        readingMode = ProtoReadingMode.valueOf(this@asProto.readingMode.name)
        pageSpacingDp = this@asProto.pageSpacingDp.coerceIn(0, 32)
    }.build()
