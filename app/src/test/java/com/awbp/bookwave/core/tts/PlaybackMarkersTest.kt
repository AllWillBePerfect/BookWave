package com.awbp.bookwave.core.tts

import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackMarkersTest {
    @Test
    fun repeatedPhrasesAreNumberedWithinEachPage() = runBlocking {
        val phrases = flowOf(
            SpeechBlock("Первая фраза. Вторая фраза. Первая фраза.", ListeningPosition(page = 1)),
            SpeechBlock("Первая фраза.", ListeningPosition(page = 2)),
        ).speechChunks().sentences().toList()
        assertEquals(listOf(0, 1, 2, 0), phrases.map { it.sentence })
        assertEquals(listOf(0, 0, 1, 0), phrases.map { it.occurrence })
    }

    @Test
    fun queuedAudioIsNotCountedAsHeard() {
        val markers = PlaybackMarkers<ListeningPosition>()
        val first = ListeningPosition(page = 2)
        val next = first.copy(chunk = 1)
        markers.enqueue(0, first)
        markers.enqueue(300, next)
        assertNull(markers.consumed(0))
        assertEquals(first, markers.consumed(1))
        assertNull(markers.consumed(300))
        assertEquals(next, markers.consumed(301))
    }

    @Test
    fun resumesInsideLongPageAndResetsIndexOnNextPage() = runBlocking {
        val source = flowOf(
            SpeechBlock("word ".repeat(120), ListeningPosition(page = 4)),
            SpeechBlock("next", ListeningPosition(page = 5)),
        )
        val all = source.speechChunks().toList()
        assertEquals(1, all[1].position.chunk)
        assertEquals(all.drop(1), source.speechChunks(1).toList())
        assertEquals(ListeningPosition(page = 5), all.last().position)
    }
}
