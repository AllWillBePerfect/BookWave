package com.awbp.bookwave.core.ui.book

import androidx.compose.material3.IconToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.component.BookWaveIcon
import com.awbp.bookwave.core.designsystem.model.ImageSourceType

@Composable
internal fun FavoriteButton(title: String, checked: Boolean, onClick: () -> Unit, enabled: Boolean = true) {
    IconToggleButton(checked = checked, onCheckedChange = { onClick() }, enabled = enabled) {
        BookWaveIcon(
            sourceType = ImageSourceType.PainterResource(
                if (checked) R.drawable.icon_bookmark else R.drawable.icon_bookmark_outline
            ),
            contentDescription = stringResource(
                if (checked) R.string.favorite_remove else R.string.favorite_add, title
            ),
        )
    }
}
