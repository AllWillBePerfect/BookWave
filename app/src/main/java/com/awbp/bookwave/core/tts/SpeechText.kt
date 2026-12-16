@file:OptIn(org.readium.r2.shared.ExperimentalReadiumApi::class)

package com.awbp.bookwave.core.tts

import android.net.Uri
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.content.Content
import org.readium.r2.shared.publication.services.content.content

internal fun epubText(book: Publication, start: Locator?) = flow {
    val iterator = requireNotNull(book.content(start)).iterator()
    while (iterator.hasNext()) {
        currentCoroutineContext().ensureActive()
        val element = iterator.next() as? Content.TextualElement ?: continue
        element.text?.let { emit(it) }
    }
}

internal fun pdfText(uri: Uri, page: Int) = flow {
    PDDocument.load(File(requireNotNull(uri.path))).use { pdf ->
        val stripper = PDFTextStripper()
        for (number in (page + 1)..pdf.numberOfPages) {
            currentCoroutineContext().ensureActive()
            stripper.startPage = number
            stripper.endPage = number
            emit(stripper.getText(pdf).replace(Regex("(?<=\\p{L})-\\r?\\n(?=\\p{Ll})"), ""))
        }
    }
}

internal fun Flow<String>.speechChunks(): Flow<String> = flow {
    val spaces = Regex("\\s+")
    collect { block ->
        val text = block.replace(spaces, " ").trim()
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
            if (chunk.any(Char::isLetterOrDigit)) emit(chunk)
            start = end
        }
    }
}