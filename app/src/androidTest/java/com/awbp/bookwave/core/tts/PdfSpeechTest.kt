@file:OptIn(androidx.pdf.ExperimentalPdfApi::class)

package com.awbp.bookwave.core.tts

import androidx.pdf.SandboxedPdfLoader
import com.awbp.bookwave.screens.pdfreader.findSpeechHighlight

import android.net.Uri
import androidx.room.Room
import com.awbp.bookwave.core.database.BookEntity
import com.awbp.bookwave.core.database.BookWaveDatabase
import kotlinx.coroutines.flow.first
import androidx.test.platform.app.InstrumentationRegistry
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.File
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class PdfSpeechTest {
    @Test
    fun startsAtCurrentPageAndContinues() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("speech", ".pdf", context.cacheDir)
        try {
            PDDocument().use { document ->
                for (word in listOf("First two hy- phenated words remain visible here", "Second", "Third")) {
                    val page = PDPage()
                    document.addPage(page)
                    PDPageContentStream(document, page).use {
                        it.beginText()
                        it.setFont(PDType1Font.HELVETICA, 12f)
                        it.newLineAtOffset(50f, 600f)
                        it.showText(word)
                        it.endText()
                    }
                }
                document.save(file)
            }
            val chunks = pdfText(Uri.fromFile(file), 1).speechChunks().toList()
            assertEquals(listOf("Second", "Third"), chunks.map { it.text })
            if (android.os.Build.VERSION.SDK_INT >= 35) {
                val pdf = SandboxedPdfLoader(context).openDocument(Uri.fromFile(file))
                try {
                    val phrase = SpeechChunk("First two hyphenated words remain visible here", ListeningPosition(page = 0))
                    val result = requireNotNull(findSpeechHighlight(pdf, phrase))
                    assertEquals(0, result.page)
                    check(result.bounds.isNotEmpty())
                } finally {
                    pdf.close()
                }
            }
            val name = "listening-${System.nanoTime()}.db"
            suspend fun withDatabase(block: suspend (BookWaveDatabase) -> Unit) {
                val db = Room.databaseBuilder(context, BookWaveDatabase::class.java, name).build()
                try {
                    block(db)
                } finally {
                    db.close()
                }
            }
            try {
                withDatabase { db ->
                    db.bookDao().insert(BookEntity("1", "PDF", "hash", 1, 0, lastPageIndex = 0))
                    ListeningRepository(db).save("1", chunks.last().position)
                }
                withDatabase { db ->
                    val repo = ListeningRepository(db)
                    val saved = requireNotNull(repo.observe("1").first())
                    assertEquals(0, db.bookDao().lastPageIndex("1"))
                    assertEquals("Third", pdfText(Uri.fromFile(file), requireNotNull(saved.page))
                        .speechChunks(saved.chunk).first().text)
                    db.bookDao().delete("1")
                    assertEquals(null, repo.observe("1").first())
                }
            } finally {
                context.deleteDatabase(name)
            }
        } finally {
            file.delete()
        }
    }
}