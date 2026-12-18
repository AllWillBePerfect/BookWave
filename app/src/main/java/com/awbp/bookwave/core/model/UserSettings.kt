package com.awbp.bookwave.core.model

data class UserSettings(
    val themeMode: ThemeMode,
    val isOledMode: Boolean,
    val isDynamicColor: Boolean,
    val shelfLayout: ShelfLayout,
    val useDocumentCovers: Boolean = false,
    val bookSortOrder: BookSortOrder = BookSortOrder.NEWEST_FIRST,
) {
    companion object {
        fun default() = UserSettings(
            themeMode = ThemeMode.SYSTEM,
            isOledMode = false,
            isDynamicColor = true,
            shelfLayout = ShelfLayout.GRID,
        )
    }
}
