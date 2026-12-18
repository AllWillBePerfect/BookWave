package com.awbp.bookwave.core.ui.book

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.core.model.FileType

@Composable
fun BookCardItem(
    title: String,
    onOpen: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isFavorite: Boolean = false,
    fileType: FileType = FileType.PDF,
    author: String? = null,
    cover: Painter? = null,
    lastPageIndex: Int? = null,
    pageCount: Int? = null,
    epubProgress: Double? = null,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onOpen,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.44f)
                .background(colors.surfaceContainerHigh)
                .clipToBounds(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            BookCover(
                title = title,
                cover = cover,
                fileType = fileType,
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .fillMaxHeight(0.78f)
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .aspectRatio(0.7f),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = author.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BookProgress(lastPageIndex, pageCount, epubProgress, reserveSpace = true)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FileTypeBadge(fileType)
                FavoriteButton(title, isFavorite, onFavoriteClick, enabled)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview() = PreviewTheme {
    Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BookCardItem("Дюна", {}, {}, Modifier.weight(1f), fileType = FileType.EPUB)
        BookCardItem("451° по Фаренгейту", {}, {}, Modifier.weight(1f), author = "Рэй Брэдбери", lastPageIndex = 42, pageCount = 256)
    }
}
