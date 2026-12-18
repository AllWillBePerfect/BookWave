@file:OptIn(org.readium.r2.shared.ExperimentalReadiumApi::class)

package com.awbp.bookwave.core.tts

import android.net.Uri
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.text.BreakIterator
import java.util.Locale
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.content.Content
import org.readium.r2.shared.publication.services.content.content

internal data class SpeechBlock(val text: String, val anchor: ListeningPosition, val element: Locator? = null)
internal data class SpeechChunk(
    val text: String,
    val position: ListeningPosition,
    val element: Locator? = null,
    val sentence: Int = 0,
    val occurrence: Int = 0,
)

private fun Locator.withRange(source: String, start: Int, end: Int): Locator {
    var from = start
    while (from < end && source[from].isWhitespace()) from++
    val until = from + source.substring(from, end).trimEnd().length
    return copy(text = Locator.Text(
        before = (text.before.orEmpty() + source.substring(maxOf(0, from - 40), from))
            .takeLast(40).ifEmpty { null },
        highlight = source.substring(from, until),
        after = (source.substring(until, minOf(source.length, until + 40)) + text.after.orEmpty())
            .take(40).ifEmpty { null },
    ))
}

internal fun Flow<SpeechChunk>.sentences() = flow {
    val splitter = BreakIterator.getSentenceInstance(Locale.forLanguageTag("ru"))
    var page: Int? = null
    val occurrences = mutableMapOf<String, Int>()
    collect { chunk ->
        if (page != chunk.position.page) {
            occurrences.clear()
            page = chunk.position.page
        }
        splitter.setText(chunk.text)
        var start = splitter.first()
        var index = 0
        while (true) {
            val end = splitter.next()
            if (end == BreakIterator.DONE) break
            val phrase = chunk.text.substring(start, end).trim()
            if (phrase.any(Char::isLetterOrDigit)) {
                val locator = chunk.element?.withRange(chunk.text, start, end)
                val occurrence = if (page == null) 0 else occurrences[phrase] ?: 0
                if (page != null) occurrences[phrase] = occurrence + 1
                emit(chunk.copy(text = phrase, element = locator, sentence = index++, occurrence = occurrence))
            }
            start = end
        }
    }
}

internal fun epubText(book: Publication, start: Locator?) = flow {
    // Count chunks relative to a stable starting point, even when paragraphs share a CSS selector.
    var anchor = ListeningPosition(locator = start)
    var resource = start?.href
    val iterator = requireNotNull(book.content(start)).iterator()
    while (iterator.hasNext()) {
        currentCoroutineContext().ensureActive()
        val element = iterator.next() as? Content.TextualElement ?: continue
        val href = element.locator.href
        if (resource != null && href != resource) {
            anchor = ListeningPosition(locator = Locator(href = href, mediaType = element.locator.mediaType))
        }
        resource = href
        element.text?.let { emit(SpeechBlock(it, anchor, element.locator)) }
    }
}

internal fun pdfText(uri: Uri, page: Int) = flow {
    PDDocument.load(File(requireNotNull(uri.path))).use { pdf ->
        val stripper = PDFTextStripper()
        for (number in (page + 1)..pdf.numberOfPages) {
            currentCoroutineContext().ensureActive()
            stripper.startPage = number
            stripper.endPage = number
            val text = stripper.getText(pdf).replace(Regex("(?<=\\p{L})-\\r?\\n(?=\\p{Ll})"), "")
            emit(SpeechBlock(text, ListeningPosition(page = number - 1)))
        }
    }
}

internal fun Flow<SpeechBlock>.speechChunks(skip: Int = 0): Flow<SpeechChunk> = flow {
    var anchor: ListeningPosition? = null
    var index = 0
    var remaining = skip
    val spaces = Regex("\\s+")
    collect { block ->
        if (anchor != block.anchor) {
            anchor = block.anchor
            index = 0
        }
        val text = block.text.replace(spaces, " ").trim()
        var start = 0
        while (start < text.length) {
            var end = minOf(start + 240, text.length)
            if (end < text.length) {
                val sentence = text.lastIndexOfAny(listOf(". ", "! ", "? "), end - 2)
                val space = text.lastIndexOf(' ', end - 1)
                if (sentence >= start + 35) end = sentence + 1
                else if (space > start) end = space
                else if (text[end - 1].isHighSurrogate()) end--
            }
            val chunk = text.substring(start, end).trim()
            if (chunk.any(Char::isLetterOrDigit)) {
                if (remaining > 0) remaining--
                else emit(SpeechChunk(chunk, block.anchor.copy(chunk = index),
                    block.element?.withRange(text, start, end)))
                index++
            }
            start = end
        }
    }
}