package com.awbp.bookwave.core.library

import android.content.Context
import android.graphics.Bitmap
import com.awbp.bookwave.core.model.BookMetadata
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.coverFitting
import org.readium.r2.shared.publication.services.isRestricted
import org.readium.r2.shared.util.asset.AssetRetriever
import org.readium.r2.shared.util.http.DefaultHttpClient
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser

@Singleton
class EpubEngine @Inject constructor(@ApplicationContext context: Context) {
    private val httpClient = DefaultHttpClient()
    private val retriever = AssetRetriever(context.contentResolver, httpClient)
    private val opener = PublicationOpener(
        publicationParser = DefaultPublicationParser(
            context, httpClient = httpClient, assetRetriever = retriever, pdfFactory = null,
        ),
    )

    suspend fun open(file: File): Publication {
        val asset = retriever.retrieve(file).getOrNull() ?: throw IOException("Unsupported EPUB")
        val publication = try {
            opener.open(asset, allowUserInteraction = false).getOrNull()
                ?: throw IOException("Cannot open EPUB")
        } catch (error: Exception) {
            asset.close()
            throw error
        }
        if (publication.isRestricted || !publication.conformsTo(Publication.Profile.EPUB) || publication.readingOrder.isEmpty()) {
            publication.close()
            throw IOException("Not a readable EPUB")
        }
        return publication
    }

    suspend fun metadata(file: File): BookMetadata? = try {
        val publication = open(file)
        try {
            val info = publication.metadata
            cacheCover(publication, file)
            BookMetadata(
                pageCount = null,
                title = info.title?.takeIf { it.isNotBlank() },
                author = info.authors.joinToString(", ") { it.name }.ifBlank { null },
                description = info.description,
            )
        } finally {
            publication.close()
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

    private suspend fun cacheCover(publication: Publication, file: File) {
        val cover = File(file.parentFile, "cover.jpg")
        try {
            val thumbnail = publication.coverFitting(android.util.Size(640, 640)) ?: return
            cover.outputStream().use {
                if (!thumbnail.compress(Bitmap.CompressFormat.JPEG, 88, it)) throw IOException()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            cover.delete()
        }
    }
}
