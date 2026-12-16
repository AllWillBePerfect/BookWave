package com.awbp.bookwave.screens.pdfreader

import com.awbp.bookwave.core.model.PageTheme
import com.awbp.bookwave.core.model.ReaderSettings
import com.awbp.bookwave.core.model.ReadingMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderSettingsUiActionTest {
    @Test
    fun sequentialChangesPreserveOtherPreferences() {
        val updated = ReaderSettings()
            .withAction(ReaderSettingsUiAction.SetTheme(PageTheme.SEPIA))
            .withAction(ReaderSettingsUiAction.SetBrightness(0.35f))
            .withAction(ReaderSettingsUiAction.SetReadingMode(ReadingMode.SPREAD))
            .withAction(ReaderSettingsUiAction.SetSpacing(0))
            .withAction(ReaderSettingsUiAction.StartFullscreen(true))
            .withAction(ReaderSettingsUiAction.KeepScreenOn(true))

        assertEquals(
            ReaderSettings(
                theme = PageTheme.SEPIA,
                brightness = 0.35f,
                keepScreenOn = true,
                startFullscreen = true,
                readingMode = ReadingMode.SPREAD,
                pageSpacingDp = 0,
            ),
            updated,
        )
    }

    @Test
    fun systemBrightnessClearsOnlyManualLevel() {
        val initial = ReaderSettings(theme = PageTheme.OLED, brightness = 0.75f)
        assertEquals(
            initial.copy(brightness = null),
            initial.withAction(ReaderSettingsUiAction.SetBrightness(null)),
        )
    }
}
