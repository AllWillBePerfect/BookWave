package com.awbp.bookwave.core.library

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

internal object PdfCover {
    private const val MAX_EDGE = 640

    fun getOrCreate(pdf: File): File? {
        val cover = File(pdf.parentFile, "cover.webp")
        if (cover.length() > 0) return cover
        return try {
            ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
                PdfRenderer(descriptor).use { renderer -> create(pdf, renderer) }
            }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    // A failed thumbnail must not prevent importing a readable document.
    fun create(pdf: File, renderer: PdfRenderer): File? {
        val folder = pdf.parentFile ?: return null
        val cover = File(folder, "cover.webp")
        return try {
            val temporary = File.createTempFile("cover-", ".tmp", folder)
            try {
                renderer.openPage(0).use { page -> render(page, temporary) }
                if (temporary.renameTo(cover)) cover else null
            } finally {
                temporary.delete()
            }
        } catch (_: IOException) {
            null
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun render(page: PdfRenderer.Page, destination: File) {
        val scale = MAX_EDGE.toFloat() / maxOf(page.width, page.height)
        val bitmap = Bitmap.createBitmap(
            (page.width * scale).roundToInt().coerceIn(1, MAX_EDGE),
            (page.height * scale).roundToInt().coerceIn(1, MAX_EDGE),
            Bitmap.Config.ARGB_8888,
        )
        try {
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            destination.outputStream().buffered().use { output ->
                if (!bitmap.compress(format, 88, output)) throw IOException("Cannot encode cover")
            }
        } finally {
            bitmap.recycle()
        }
    }
}
