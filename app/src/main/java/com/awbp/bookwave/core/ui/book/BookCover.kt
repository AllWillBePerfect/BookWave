package com.awbp.bookwave.core.ui.book

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.core.model.FileType
import java.io.File

internal val LocalUseDocumentCovers = staticCompositionLocalOf { false }

@Composable
internal fun BookCover(
    title: String,
    cover: Painter?,
    fileType: FileType,
    modifier: Modifier = Modifier,
    author: String? = null,
) {
    val jacket = modifier.size(width = 84.dp, height = 126.dp)
        .clip(RoundedCornerShape(2.dp))
    if (cover != null) {
        Image(cover, contentDescription = null, modifier = jacket, contentScale = ContentScale.Fit)
    } else {
        IllustratedCover(title, author, fileType, jacket)
    }
}

@Composable
internal fun rememberBookCover(bookId: String, loadCover: suspend (String) -> File?): Painter? {
    if (!LocalUseDocumentCovers.current) return null
    val file by produceState<File?>(initialValue = null, key1 = bookId) {
        value = loadCover(bookId)
    }
    val painter = rememberAsyncImagePainter(file ?: return null)
    val state by painter.state.collectAsStateWithLifecycle()
    return painter.takeIf { state is AsyncImagePainter.State.Success }
}

@PreviewLightDark
@Composable
private fun IllustratedCoversPreview() = PreviewTheme {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BookCover("Я, робот", null, FileType.EPUB, author = "Айзек Азимов")
            BookCover("Белые ночи", null, FileType.EPUB, author = "Фёдор Достоевский")
            BookCover("Дама с собачкой", null, FileType.EPUB, author = "Антон Чехов")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BookCover("Маяк", null, FileType.PDF)
            BookCover("Война и мир", null, FileType.EPUB, author = "Лев Толстой")
            BookCover("Мастер и Маргарита", null, FileType.EPUB, author = "Михаил Булгаков")
        }
    }
}

@PreviewLightDark
@Composable
private fun BookCoverPreview() = PreviewTheme {
    Row(
        modifier = Modifier.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BookCover(title = "451° по Фаренгейту", cover = null, fileType = FileType.PDF)
        BookCover(title = "Дюна", cover = null, fileType = FileType.EPUB)
        BookCover(title = "Дюна", cover = painterResource(R.drawable.icon_book), fileType = FileType.EPUB)
    }
}
