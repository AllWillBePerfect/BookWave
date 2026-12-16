package com.awbp.bookwave.core.ui.book

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.component.BookWaveIcon
import com.awbp.bookwave.core.designsystem.model.ImageSourceType
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme
import com.awbp.bookwave.core.model.FileType

@Composable
fun FileTypeBadge(
    fileType: FileType
) {

    val painterRes = when (fileType) {
        FileType.PDF -> R.drawable.icon_file
        FileType.EPUB -> R.drawable.icon_book
    }

    Row(
        modifier = Modifier
            .background(fileType.background, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BookWaveIcon(
            sourceType = ImageSourceType.PainterResource(painterRes),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = fileType.foreground,
        )

        Text(
            text = fileType.name,
            style = MaterialTheme.typography.labelMedium,
            color = fileType.foreground,
        )
    }
}

private class PreviewProvider : PreviewParameterProvider<FileType> {
    override val values: Sequence<FileType>
        get() = FileType.entries.asSequence()

}

@PreviewLightDark
@Composable
private fun Preview(
    @PreviewParameter(PreviewProvider::class) params: FileType
) = PreviewTheme {
    FileTypeBadge(params)
}
