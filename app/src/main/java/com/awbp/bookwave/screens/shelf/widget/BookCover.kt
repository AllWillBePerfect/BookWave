package com.awbp.bookwave.screens.shelf.widget

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import java.io.File
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.R
import com.awbp.bookwave.screens.shelf.widget.models.FileType
import com.awbp.bookwave.ui.theme.PreviewTheme

@Composable
internal fun BookCover(
    title: String,
    cover: Painter?,
    fileType: FileType,
    modifier: Modifier = Modifier,
) {
    val jacket = modifier.size(width = 84.dp, height = 120.dp)
        .clip(RoundedCornerShape(2.dp))
    if (cover != null) {
        Image(cover, contentDescription = null, modifier = jacket, contentScale = ContentScale.Fit)
    } else {
        Row(modifier = jacket.background(fileType.background)) {
            Spacer(Modifier.fillMaxHeight().width(5.dp).background(fileType.foreground))
            Text(
                text = title,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
                fontFamily = FontFamily.Serif,
                style = MaterialTheme.typography.titleSmall,
                color = fileType.foreground,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun rememberBookCover(bookId: String, loadCover: suspend (String) -> File?): Painter? {
    val file by produceState<File?>(initialValue = null, key1 = bookId) {
        value = loadCover(bookId)
    }
    val painter = rememberAsyncImagePainter(file ?: return null)
    val state by painter.state.collectAsStateWithLifecycle()
    return painter.takeIf { state is AsyncImagePainter.State.Success }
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
