package com.awbp.bookwave.core.model

import com.awbp.bookwave.core.settings.ThemeMode

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isOledMode: Boolean = false,
)
