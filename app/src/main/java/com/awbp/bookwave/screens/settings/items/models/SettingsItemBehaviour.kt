package com.awbp.bookwave.screens.settings.items.models

sealed class SettingsItemBehaviour(
    open val onClick: () -> Unit
) {
    data class Single(override val onClick: () -> Unit) : SettingsItemBehaviour(onClick)
    data class Switch(
        val isEnable: Boolean,
        override val onClick: () -> Unit
    ) : SettingsItemBehaviour(onClick)
}