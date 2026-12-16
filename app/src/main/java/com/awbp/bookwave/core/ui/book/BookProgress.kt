package com.awbp.bookwave.core.ui.book

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.R

@Composable
internal fun BookProgress(lastPageIndex: Int?, pageCount: Int?, epubProgress: Double? = null) {
    if (epubProgress != null) {
        val progress = epubProgress.toFloat().coerceIn(0f, 1f)
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Text("${(progress * 100).toInt()} %", style = MaterialTheme.typography.labelSmall)
        }
        return
    }
    if (lastPageIndex == null || pageCount == null || pageCount <= 0) return
    val current = lastPageIndex.coerceIn(0, pageCount - 1) + 1
    val fraction = current.toFloat() / pageCount
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
        Text(
            text = stringResource(R.string.shelf_progress, current, pageCount, (fraction * 100).toInt()),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
