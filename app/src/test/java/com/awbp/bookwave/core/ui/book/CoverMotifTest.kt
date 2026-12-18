package com.awbp.bookwave.core.ui.book

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverMotifTest {
    @Test
    fun selectsIllustrationFromTitle() {
        assertEquals(CoverMotif.NIGHT, CoverMotif.forTitle("Белые ночи"))
        assertEquals(CoverMotif.CARDS, CoverMotif.forTitle("Пиковая дама"))
        assertEquals(CoverMotif.BLOSSOM, CoverMotif.forTitle("ВИШНЁВЫЙ САД"))
        assertEquals(CoverMotif.HEART, CoverMotif.forTitle("Первая любовь"))
        assertEquals(CoverMotif.SEA, CoverMotif.forTitle("Осада острова"))
    }

    @Test
    fun unknownTitleKeepsMotifAcrossCaseAndWhitespaceChanges() {
        assertEquals(CoverMotif.forTitle("Обломов"), CoverMotif.forTitle("  ОБЛОМОВ  "))
    }
}
