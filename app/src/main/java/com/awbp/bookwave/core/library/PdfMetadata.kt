package com.awbp.bookwave.core.library

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.File
import java.io.IOException

data class PdfMetadata(
    val pageCount: Int,
    val title: String? = null,
    val author: String? = null,
    val description: String? = null,
)

internal object PdfMetadataReader {
    fun read(file: File, createCover: Boolean = false): PdfMetadata? {
        val pages = try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    if (renderer.pageCount == 0) return null
                    if (createCover) PdfCover.create(file, renderer)
                    renderer.pageCount
                }
            }
        } catch (_: IOException) {
            return null
        } catch (_: SecurityException) {
            return null
        }

        return try {
            PDDocument.load(file).use { document ->
                val info = document.documentInformation
                PdfMetadata(
                    pageCount = pages,
                    title = info.title.clean(512),
                    author = info.author.clean(512),
                    description = info.subject.clean(4096),
                )
            }
        } catch (_: IOException) {
            PdfMetadata(pages)
        } catch (_: RuntimeException) {
            // Some readable PDFs contain malformed document information.
            PdfMetadata(pages)
        }
    }

    private fun String?.clean(limit: Int): String? =
        this?.trim()?.take(limit)?.replace(Regex("\\s+"), " ")?.ifBlank { null }
}
