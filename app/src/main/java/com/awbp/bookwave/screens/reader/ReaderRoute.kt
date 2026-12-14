package com.awbp.bookwave.screens.reader

import android.os.Build
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.fragment.compose.AndroidFragment
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.pdf.viewer.fragment.PdfViewerFragment
import com.awbp.bookwave.core.widget.BookWaveScaffoldWrapper
import com.awbp.bookwave.ui.theme.PreviewTheme

@Composable
fun ReaderRoute(
    onBackClick: () -> Unit,
    viewModel: ReaderViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReaderScreen(state, onBackClick)
}

@Composable
private fun ReaderScreen(state: ReaderUiState, onBackClick: () -> Unit) {
    val title = (state as? ReaderUiState.Ready)?.uri?.lastPathSegment?.removeSuffix(".pdf")
    BookWaveScaffoldWrapper(
        title = title ?: "Чтение",
        onNavigationIconClick = onBackClick,
        isLoading = state == ReaderUiState.Loading,
    ) {
        when (state) {
            ReaderUiState.Loading -> Unit
            ReaderUiState.Unavailable -> Text("Книга недоступна")
            is ReaderUiState.Ready -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    AndroidFragment<PdfViewerFragment>(modifier = Modifier.fillMaxSize()) { viewer ->
                        if (viewer.documentUri != state.uri) viewer.documentUri = state.uri
                    }
                } else {
                    Text("Встроенный просмотр PDF недоступен на этой версии Android")
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview() = PreviewTheme {
    ReaderScreen(ReaderUiState.Unavailable, onBackClick = {})
}
