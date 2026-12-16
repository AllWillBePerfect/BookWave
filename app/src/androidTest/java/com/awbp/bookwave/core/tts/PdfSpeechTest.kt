package com.awbp.bookwave.core.tts

import android.net.Uri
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
                for (word in listOf("First", "Second", "Third")) {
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
            assertEquals(listOf("Second", "Third"), pdfText(Uri.fromFile(file), 1).speechChunks().toList())
        } finally {
            file.delete()
        }
    }
}