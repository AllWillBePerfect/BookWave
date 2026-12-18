package com.awbp.bookwave.core.ui.book

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.awbp.bookwave.core.model.CoverMotif
import com.awbp.bookwave.core.model.FileType

internal class CoverGalleryProvider : PreviewParameterProvider<List<CoverMotif>> {
    override val values = CoverMotif.entries.chunked(10).asSequence()
}

@Preview(name = "Обложки BookWave", widthDp = 628, showBackground = true, backgroundColor = 0xFF17171F)
@Composable
private fun BookCoverGalleryPreview(
    @PreviewParameter(CoverGalleryProvider::class) motifs: List<CoverMotif>,
) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        motifs.chunked(5).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { motif ->
                    val palette = CoverPalette.entries.firstOrNull { it.name == motif.name }
                        ?: CoverPalette.entries[motif.ordinal % CoverPalette.entries.size]
                    IllustratedCover(
                        title = motif.name.lowercase().replaceFirstChar { it.uppercase() },
                        author = "BookWave ${motif.ordinal + 1}",
                        fileType = FileType.EPUB,
                        modifier = Modifier.size(112.dp, 168.dp).clip(RoundedCornerShape(3.dp)),
                        design = CoverDesign(motif, palette),
                    )
                }
            }
        }
    }
}
