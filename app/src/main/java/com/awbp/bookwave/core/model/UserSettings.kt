package com.awbp.bookwave.core.model

data class UserSettings(
    val themeMode: ThemeMode,
    val isOledMode: Boolean,
    val isDynamicColor: Boolean,
    val shelfLayout: ShelfLayout,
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
