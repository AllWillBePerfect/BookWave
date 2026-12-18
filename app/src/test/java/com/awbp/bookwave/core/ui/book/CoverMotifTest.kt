package com.awbp.bookwave.core.ui.book

import com.awbp.bookwave.core.model.CoverMotif
import com.awbp.bookwave.domain.cover.ResolveBookCoverUseCase
import org.junit.Assert.assertEquals
import org.junit.Test

class CoverMotifTest {
    @Test
    fun selectsIllustrationFromTitle() {
        assertEquals(CoverMotif.NIGHT, ResolveBookCoverUseCase("Белые ночи"))
        assertEquals(CoverMotif.CARDS, ResolveBookCoverUseCase("Пиковая дама"))
        assertEquals(CoverMotif.BLOSSOM, ResolveBookCoverUseCase("ВИШНЁВЫЙ САД"))
        assertEquals(CoverMotif.HEART, ResolveBookCoverUseCase("Первая любовь"))
        assertEquals(CoverMotif.SEA, ResolveBookCoverUseCase("Осада острова"))
    }

    @Test
    fun resolvesNewIllustrationsAndSpecificTitles() {
        assertEquals(100, CoverMotif.entries.mapNotNull { it.drawable }.distinct().size)
        assertEquals(CoverMotif.DOG, ResolveBookCoverUseCase("Дама с собачкой"))
        assertEquals(CoverMotif.ROBOT, ResolveBookCoverUseCase("Я, робот"))
        assertEquals(CoverMotif.SWORD, ResolveBookCoverUseCase("Война и мир"))
        assertEquals(CoverMotif.DRAGON, ResolveBookCoverUseCase("The Dragon"))
        assertEquals(CoverMotif.CAT, ResolveBookCoverUseCase("Мастер и Маргарита"))
    }

    @Test
    fun unknownTitleKeepsMotifAcrossCaseAndWhitespaceChanges() {
        assertEquals(ResolveBookCoverUseCase("Обломов"), ResolveBookCoverUseCase("  ОБЛОМОВ  "))
    }
}
