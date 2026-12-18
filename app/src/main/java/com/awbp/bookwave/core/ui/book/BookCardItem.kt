package com.awbp.bookwave.core.ui.book

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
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
                .aspectRatio(1.03f)
                .background(
                    if (cover == null) lerp(colors.surfaceContainerLow, rememberCoverDesign(title, author).palette.paper, 0.14f)
                    else colors.surfaceContainerLow,
                ),
            contentAlignment = Alignment.Center,
        ) {
            BookCover(
                title = title,
                author = author,
                cover = cover,
                fileType = fileType,
                modifier = Modifier.fillMaxHeight(0.84f).aspectRatio(2f / 3f),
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
        BookCardItem("Белые ночи", {}, {}, Modifier.weight(1f), fileType = FileType.EPUB, author = "Фёдор Достоевский")
        BookCardItem("Пиковая дама", {}, {}, Modifier.weight(1f), author = "Александр Пушкин", lastPageIndex = 42, pageCount = 256)
    }
}
