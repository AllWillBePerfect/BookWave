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
import com.awbp.bookwave.ui.theme.PreviewTheme

@Composable
internal fun BookCover(
    title: String,
    cover: Painter?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val jacket = modifier.size(width = 84.dp, height = 120.dp)
        .clip(RoundedCornerShape(2.dp))
    if (cover != null) {
        Image(cover, contentDescription = null, modifier = jacket, contentScale = ContentScale.Fit)
    } else {
        Row(modifier = jacket.background(colors.primaryContainer)) {
            Spacer(Modifier.fillMaxHeight().width(5.dp).background(colors.primary))
            Text(
                text = title,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
                fontFamily = FontFamily.Serif,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onPrimaryContainer,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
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
        BookCover(title = "Дюна", cover = null)
        BookCover(title = "Дюна", cover = painterResource(R.drawable.icon_book))
    }
}
