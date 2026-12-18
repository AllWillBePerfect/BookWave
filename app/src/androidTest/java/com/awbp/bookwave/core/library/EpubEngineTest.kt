package com.awbp.bookwave.core.library

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.awbp.bookwave.core.database.BookEntity
import com.awbp.bookwave.core.database.BookWaveDatabase
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.screens.epubreader.chapters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import com.awbp.bookwave.core.tts.epubText
import com.awbp.bookwave.core.tts.ListeningRepository
import com.awbp.bookwave.core.tts.sentences
import com.awbp.bookwave.core.tts.speechChunks
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EpubEngineTest {
    @Test
    fun opensLocalBookAndRejectsBrokenArchive() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val engine = EpubEngine(context)
        val directory = File(context.cacheDir, "epub-test-${System.nanoTime()}")
        directory.mkdir()
        val file = File(directory, "test.epub")
        try {
            file.writeText("not an EPUB")
            assertNull(engine.metadata(file))
            ZipOutputStream(file.outputStream()).use { zip ->
                zip.entry("mimetype", "application/epub+zip")
                zip.entry("META-INF/container.xml", """
                    <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                      <rootfiles>
                        <rootfile full-path="book.opf" media-type="application/oebps-package+xml"/>
                      </rootfiles>
                    </container>
                """)
                zip.entry("book.opf", """
                    <package version="3.0" unique-identifier="id" xmlns="http://www.idpf.org/2007/opf">
                      <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                        <dc:identifier id="id">urn:example:book</dc:identifier>
                        <dc:language>ru</dc:language>
                        <dc:title>Море</dc:title>
                        <dc:creator>Автор</dc:creator>
                        <meta property="dcterms:modified">2025-01-01T00:00:00Z</meta>
                      </metadata>
                      <manifest>
                        <item id="text" href="text.xhtml" media-type="application/xhtml+xml"/>
                        <item id="nav" href="nav.xhtml" properties="nav" media-type="application/xhtml+xml"/>
                      </manifest>
                      <spine><itemref idref="text"/></spine>
                    </package>
                """)
                zip.entry("nav.xhtml", """
                    <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
                      <head><title>Главы</title></head>
                      <body><nav epub:type="toc"><ol><li><a href="text.xhtml">Море</a>
                        <ol><li><a href="text.xhtml#shore">Берег</a></li></ol></li></ol></nav></body>
                    </html>
                """)
                zip.entry("text.xhtml", """
                    <html xmlns="http://www.w3.org/1999/xhtml">
                      <head><title>Море</title></head><body><p id="shore">На берегу.</p><p>Вторая строка. Ещё текст.</p></body>
                    </html>
                """)
            }
            val metadata = requireNotNull(engine.metadata(file))
            assertEquals("Море", metadata.title)
            assertEquals("Автор", metadata.author)
            val book = engine.open(file)
            try {
                assertEquals(1, book.readingOrder.size)
                val spoken = epubText(book, null).speechChunks().sentences().first()
                assertEquals("На берегу.", spoken.text)
                assertEquals(spoken.text, spoken.element?.text?.highlight)
                val chapters = book.chapters()
                assertEquals(listOf("Море", "Берег"), chapters.map { it.link.title })
                assertEquals(listOf(0, 1), chapters.map { it.depth })
                val position = requireNotNull(book.locatorFromLink(chapters.last().link))
                val json = position.toJSON().toString()
                val db = Room.inMemoryDatabaseBuilder(context, BookWaveDatabase::class.java).build()
                try {
                    db.bookDao().insert(BookEntity("1", "Море", "hash", 1, 0, fileType = "EPUB"))
                    val listening = ListeningRepository(db)
                    val second = epubText(book, position).speechChunks(1).first()
                    assertEquals("Вторая строка. Ещё текст.", second.text)
                    val phrases = kotlinx.coroutines.flow.flowOf(second).sentences().toList()
                    assertEquals(" Ещё текст.", phrases.first().element?.text?.after?.take(" Ещё текст.".length))
                    assertEquals("Вторая строка. ", phrases.last().element?.text?.before?.takeLast("Вторая строка. ".length))
                    listening.save("1", second.position)
                    val restored = requireNotNull(ListeningRepository(db).observe("1").first())
                    assertEquals(1, restored.chunk)
                    assertEquals(second.text, epubText(book, restored.locator).speechChunks(restored.chunk).first().text)
                    listening.clear("1")
                    assertNull(listening.observe("1").first())
                    val repo = DefaultBookmarkRepository(db.bookmarkDao())
                    repo.addEpubBookmark("1", json)
                    repo.addEpubBookmark("1", json)
                    assertEquals(AppResult.Success(listOf(json)), repo.observeEpubBookmarks("1").first())
                    assertEquals(AppResult.Success(emptyList<Any>()), repo.observeBookmarks("1").first())
                    repo.removeEpubBookmark("1", json)
                    assertEquals(AppResult.Success(emptyList<String>()), repo.observeEpubBookmarks("1").first())
                } finally {
                    db.close()
                }
            } finally {
                book.close()
            }
        } finally {
            directory.deleteRecursively()
        }
    }

    private fun ZipOutputStream.entry(path: String, text: String) {
        val bytes = text.trimIndent().toByteArray()
        putNextEntry(ZipEntry(path).apply {
            method = ZipEntry.STORED
            size = bytes.size.toLong()
            crc = CRC32().apply { update(bytes) }.value
        })
        write(bytes)
        closeEntry()
    }
}
