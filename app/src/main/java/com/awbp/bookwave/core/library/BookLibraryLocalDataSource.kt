package com.awbp.bookwave.core.library

import com.awbp.bookwave.core.database.BookDao
import com.awbp.bookwave.core.database.BookEntity
import com.awbp.bookwave.core.model.AppResult
import com.awbp.bookwave.core.model.FileType
import com.awbp.bookwave.core.model.BookMetadata
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class BookLibraryLocalDataSource(
    private val directory: File,
    private val dao: BookDao,
) {
    private val mutex = Mutex()
    private var indexed = false

    suspend fun initialize() = mutex.withLock { indexExistingBooks() }

    // Recover interrupted filesystem changes and index pre-Room imports once per process.
    private suspend fun indexExistingBooks() {
        if (indexed) return
        val known = dao.ids().toMutableSet()
        val folders = if (directory.exists()) {
            directory.listFiles() ?: throw IOException("Unable to read the book library.")
        } else {
            emptyArray()
        }
        for (folder in folders) {
            if (folder.name.startsWith(INCOMING_PREFIX)) {
                folder.deleteRecursively()
                continue
            }
            if (!folder.isDirectory || !isBookId(folder.name)) continue
            val file = bookIn(folder) ?: continue
            if (known.remove(folder.name)) continue
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().buffered().use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            dao.insert(file.toBook(folder.name, digest.digest().toHexString()))
        }
        for (id in known) dao.delete(id)
        indexed = true
    }

    private fun File.toBook(id: String, hash: String) = BookEntity(
        id = id,
        title = nameWithoutExtension,
        fileType = extension.uppercase(),
        sha256 = hash,
        fileSize = length(),
        addedAt = parentFile!!.lastModified(),
    )

    private fun isBookId(id: String): Boolean = try {
        UUID.fromString(id).toString() == id
    } catch (_: IllegalArgumentException) {
        false
    }

    private fun bookIn(folder: File): File? {
        val files = folder.listFiles() ?: throw IOException("Cannot read book folder.")
        return files.singleOrNull { it.isFile && it.extension.lowercase() in setOf("pdf", "epub") }
    }

    suspend fun findBook(bookId: String): File = mutex.withLock {
        if (!isBookId(bookId)) throw IOException("Invalid book ID.")
        bookIn(File(directory, bookId)) ?: throw IOException("Book unavailable.")
    }

    suspend fun importBook(
        fileName: String,
        prepareBook: suspend (File) -> BookMetadata?,
        format: FileType = if (fileName.endsWith(".epub", true)) FileType.EPUB else FileType.PDF,
        openInput: () -> InputStream,
    ): AppResult<Unit, LibraryError> = mutex.withLock {
        indexExistingBooks()
        if (!directory.mkdirs() && !directory.isDirectory) {
            throw IOException("Unable to create the book library.")
        }

        val id = UUID.randomUUID().toString()
        val staging = File(directory, "${INCOMING_PREFIX}$id")
        if (!staging.mkdir()) throw IOException("Unable to prepare the book import.")

        try {
            val file = File(staging, "${bookTitle(fileName, format)}.${format.name.lowercase()}")
            val digest = MessageDigest.getInstance("SHA-256")
            val coroutine = currentCoroutineContext()
            DigestInputStream(openInput(), digest).use { input ->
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

            val hash = digest.digest().toHexString()
            if (dao.containsHash(hash)) return@withLock AppResult.Failure(LibraryError.DUPLICATE)
            val metadata = if (file.length() > 0) prepareBook(file) else null
            if (metadata == null) {
                return@withLock AppResult.Failure(
                    if (format == FileType.EPUB) LibraryError.INVALID_EPUB else LibraryError.INVALID_PDF
                )
            }

            val book = file.toBook(id, hash).copy(
                title = metadata.title ?: file.nameWithoutExtension,
                author = metadata.author,
                description = metadata.description,
                pageCount = metadata.pageCount,
            )
            coroutine.ensureActive()
            withContext(NonCancellable) {
                val destination = File(directory, id)
                if (!staging.renameTo(destination)) throw IOException("Unable to finish import.")
                try {
                    dao.insert(book)
                } catch (error: Exception) {
                    if (!destination.deleteRecursively()) indexed = false
                    throw error
                }
            }
            AppResult.Success(Unit)
        } finally {
            staging.deleteRecursively()
        }
    }

    suspend fun deleteBook(bookId: String) = mutex.withLock {
        if (!isBookId(bookId)) throw IOException("Invalid book ID.")
        indexExistingBooks()
        val folder = File(directory, bookId)
        val trash = File(directory, "${INCOMING_PREFIX}$bookId")
        withContext(NonCancellable) {
            if (folder.exists() && !folder.renameTo(trash)) throw IOException("Cannot remove book.")
            try {
                dao.delete(bookId)
            } catch (error: Exception) {
                if (trash.exists() && !trash.renameTo(folder)) indexed = false
                throw error
            }
            trash.deleteRecursively()
        }
    }

    private fun bookTitle(fileName: String, format: FileType): String {
        val name = fileName.substringAfterLast('/').substringAfterLast('\\')
        val title = if (name.endsWith(".$format", true)) name.substringBeforeLast('.') else name
        return title.filterNot(Char::isISOControl).trim(' ', '.').take(80).ifBlank { format.name }
    }

    private companion object {
        const val INCOMING_PREFIX = ".incoming-"
    }
}
