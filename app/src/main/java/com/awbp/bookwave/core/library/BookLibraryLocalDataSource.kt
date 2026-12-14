package com.awbp.bookwave.core.library

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class BookLibraryLocalDataSource(
    private val directory: File,
) {
    private val mutex = Mutex()

    suspend fun listBooks(): List<LocalBook> = mutex.withLock {
        if (!directory.exists()) return@withLock emptyList()

        val entries = directory.listFiles() ?: throw IOException("Unable to read the book library.")
        entries.filter { it.name.startsWith(INCOMING_PREFIX) }.forEach { it.deleteRecursively() }

        entries.asSequence()
            .filter { it.isDirectory && !it.name.startsWith(INCOMING_PREFIX) }
            .sortedByDescending { it.lastModified() }
            .mapNotNull { folder ->
                pdfIn(folder)
                    ?.let { file -> LocalBook(id = folder.name, title = file.nameWithoutExtension) }
            }
            .toList()
    }

    private fun pdfIn(folder: File): File? =
        folder.listFiles()?.singleOrNull { it.isFile && it.extension == "pdf" }

    suspend fun findPdf(bookId: String): File = mutex.withLock {
        val id = try {
            UUID.fromString(bookId)
        } catch (_: IllegalArgumentException) {
            throw IOException("Invalid book ID.")
        }
        if (id.toString() != bookId) throw IOException("Invalid book ID.")
        pdfIn(File(directory, bookId)) ?: throw IOException("Book unavailable.")
    }

    suspend fun importPdf(
        fileName: String,
        canOpenPdf: (File) -> Boolean,
        openInput: () -> InputStream,
    ): Boolean = mutex.withLock {
        if (!directory.mkdirs() && !directory.isDirectory) {
            throw IOException("Unable to create the book library.")
        }

        val id = UUID.randomUUID().toString()
        val staging = File(directory, "${INCOMING_PREFIX}$id")
        if (!staging.mkdir()) throw IOException("Unable to prepare the book import.")

        try {
            val file = File(staging, "${pdfTitle(fileName)}.pdf")
            val coroutine = currentCoroutineContext()
            openInput().use { input ->
                file.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        coroutine.ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                    }
                }
            }

            coroutine.ensureActive()
            if (file.length() == 0L || !canOpenPdf(file)) return@withLock false
            coroutine.ensureActive()
            if (!staging.renameTo(File(directory, id))) {
                throw IOException("Unable to finish the book import.")
            }
            true
        } finally {
            staging.deleteRecursively()
        }
    }

    suspend fun deletePdf(bookId: String) = mutex.withLock {
        require(UUID.fromString(bookId).toString() == bookId) { "Invalid book ID." }

        val folder = File(directory, bookId)
        if (!folder.exists()) return@withLock

        if (!folder.deleteRecursively()) {
            throw IOException("Unable to delete the book.")
        }
    }

    private fun pdfTitle(fileName: String): String {
        val name = fileName.substringAfterLast('/').substringAfterLast('\\')
        val title = if (name.endsWith(".pdf", ignoreCase = true)) name.dropLast(4) else name
        return title.filterNot(Char::isISOControl).trim(' ', '.').take(80).ifBlank { "PDF" }
    }

    private companion object {
        const val INCOMING_PREFIX = ".incoming-"
    }
}
