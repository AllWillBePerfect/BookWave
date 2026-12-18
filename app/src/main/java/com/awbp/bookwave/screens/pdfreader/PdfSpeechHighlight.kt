@file:OptIn(androidx.pdf.ExperimentalPdfApi::class)

package com.awbp.bookwave.screens.pdfreader

import android.graphics.RectF
import androidx.compose.runtime.*
import androidx.pdf.Highlight
import androidx.pdf.PdfDocument
import androidx.pdf.PdfPoint
import androidx.pdf.PdfRect
import androidx.pdf.view.PdfView
import com.awbp.bookwave.core.tts.SpeechChunk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val SPEECH_COLOR = 0x66FFB300
internal data class PdfSpeechHighlight(
    val page: Int,
    val width: Int,
    val height: Int,
    val bounds: List<RectF>,
)

internal fun speechFragments(text: String): List<String> {
    val words = text.split(' ').filter(String::isNotBlank)
    if (words.size < 4) return emptyList()
    val size = (words.size + 3) / 4
    return words.chunked(maxOf(2, size)).filter { it.size >= 2 }.map { it.joinToString(" ") }
}

internal suspend fun findSpeechHighlight(document: PdfDocument, chunk: SpeechChunk): PdfSpeechHighlight? {
    val page = chunk.position.page ?: return null
    if (page !in 0 until document.pageCount) return null
    return withContext(Dispatchers.IO) {
        try {
            val matches = document.searchDocument(chunk.text, page..page)[page]
            val exact = matches?.getOrNull(chunk.occurrence)?.bounds.orEmpty()
            val bounds = exact.ifEmpty {
                // PDFBox and the viewer may disagree on hyphenation or line breaks.
                val parts = speechFragments(chunk.text).mapNotNull { fragment ->
                    document.searchDocument(fragment, page..page)[page]?.singleOrNull()
                }
                if (parts.zipWithNext().any { (a, b) -> a.textStartIndex >= b.textStartIndex }) {
                    return@withContext null
                }
                parts.flatMap { it.bounds }
            }
            if (bounds.isEmpty()) return@withContext null
            val info = document.getPageInfo(page)
            PdfSpeechHighlight(page, info.width, info.height, bounds)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Search is unavailable for some PDF backends. Page navigation still works.
            null
        }
    }
}

@Composable
internal fun FollowPdfSpeech(view: PdfView?, spoken: SpeechChunk?) {
    if (view == null || spoken == null) return
    val document = view.pdfDocument ?: return
    val page = spoken.position.page ?: return
    if (page !in 0 until document.pageCount) return
    DisposableEffect(view, document, page) {
        onDispose {
            if (view.pdfDocument === document) view.setHighlights(emptyList())
        }
    }
    LaunchedEffect(view, document, spoken) {
        val match = findSpeechHighlight(document, spoken)
        if (view.pdfDocument !== document) return@LaunchedEffect
        val first = match?.bounds?.firstOrNull()
        if (first == null) {
            view.setHighlights(emptyList())
            view.scrollToPage(page)
        } else {
            view.setHighlights(match.bounds.map {
                Highlight(PdfRect(page, it.left, it.top, it.right, it.bottom), SPEECH_COLOR)
            })
            view.scrollToPosition(PdfPoint(page, first.centerX(), first.centerY()))
        }
    }
}