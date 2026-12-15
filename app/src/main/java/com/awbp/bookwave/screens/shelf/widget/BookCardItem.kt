package com.awbp.bookwave.screens.shelf.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.R
import com.awbp.bookwave.screens.shelf.widget.models.FileType
import com.awbp.bookwave.ui.theme.PreviewTheme

@Composable
fun BookCardItem(
    title: String,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fileType: FileType = FileType.PDF,
    author: String? = null,
    cover: Painter? = null,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onOpen,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(156.dp)
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            BookCover(title = title, cover = cover, fileType = fileType)
            IconButton(
                onClick = onDelete,
                enabled = enabled,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
            ) {
                Box(
                    modifier = Modifier.size(36.dp).background(colors.surface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Delete, stringResource(R.string.shelf_delete_book, title),
                        modifier = Modifier.size(20.dp))
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!author.isNullOrBlank()) {
                Text(author, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FileTypeBadge(fileType)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null,
                    tint = colors.primary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview() = PreviewTheme {
    Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BookCardItem("Дюна", {}, {}, Modifier.weight(1f), fileType = FileType.EPUB, author = "Фрэнк Герберт")
        BookCardItem("451° по Фаренгейту", {}, {}, Modifier.weight(1f), author = "Рэй Брэдбери")
    }
}
