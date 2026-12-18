package com.awbp.bookwave.core.ui.book

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.R

@Composable
internal fun BookProgress(
    lastPageIndex: Int?,
    pageCount: Int?,
    epubProgress: Double? = null,
    reserveSpace: Boolean = false,
) {
    val progress: Float?
    val label: String
    when {
        epubProgress != null -> {
            progress = epubProgress.toFloat().coerceIn(0f, 1f)
            label = "${(progress * 100).toInt()} %"
        }
        lastPageIndex != null && pageCount != null && pageCount > 0 -> {
            val current = lastPageIndex.coerceIn(0, pageCount - 1) + 1
            progress = current.toFloat() / pageCount
            label = stringResource(R.string.shelf_progress, current, pageCount, (progress * 100).toInt())
        }
        reserveSpace -> {
            progress = null
            label = ""
        }
        else -> return
    }

    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Box(Modifier.fillMaxWidth().height(4.dp)) {
            if (progress != null) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            }
        }
        Text(
            text = label,
            color = if (epubProgress == null) MaterialTheme.colorScheme.onSurfaceVariant else LocalContentColor.current,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = if (reserveSpace || epubProgress == null) 4.dp else 0.dp),
            maxLines = if (reserveSpace) 1 else Int.MAX_VALUE,
            overflow = TextOverflow.Ellipsis,
        )
    }
}