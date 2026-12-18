package com.awbp.bookwave.screens.reader

import android.os.Build
import android.os.Bundle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import com.awbp.bookwave.core.ui.reader.spokenChunk
import com.awbp.bookwave.screens.pdfreader.FollowPdfSpeech
import com.awbp.bookwave.core.tts.SpeechBook
import com.awbp.bookwave.core.ui.reader.SpeechControls
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.fragment.compose.AndroidFragment
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awbp.bookwave.core.designsystem.component.BookWaveScaffoldWrapper
import com.awbp.bookwave.core.designsystem.theme.PreviewTheme

// Maps white paper to charcoal and black ink to off-white, preserving alpha.
private val nightPageFilter = ColorFilter.colorMatrix(
    ColorMatrix(floatArrayOf(
        -0.84f, 0f, 0f, 0f, 238f,
        0f, -0.84f, 0f, 0f, 238f,
        0f, 0f, -0.84f, 0f, 238f,
        0f, 0f, 0f, 1f, 0f,
    ))
)

@Composable
fun ReaderRoute(
    darkTheme: Boolean,
    onBackClick: () -> Unit,
    viewModel: ReaderViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ReaderScreen(
        state = state,
        darkTheme = darkTheme,
        onBackClick = onBackClick,
        onPageChanged = { viewModel.onAction(ReaderUiAction.PageChanged(it)) },
        onOpened = { viewModel.onAction(ReaderUiAction.Opened) },
    )
}

@OptIn(androidx.pdf.ExperimentalPdfApi::class)
@Composable
private fun ReaderScreen(
    state: ReaderUiState,
    darkTheme: Boolean,
    onBackClick: () -> Unit,
    onPageChanged: (Int) -> Unit = {},
    onOpened: () -> Unit = {},
) {
    val title = (state as? ReaderUiState.Ready)?.uri?.lastPathSegment?.removeSuffix(".pdf")
    val page = remember(state) { mutableIntStateOf((state as? ReaderUiState.Ready)?.pageIndex ?: 0) }
    BookWaveScaffoldWrapper(
        bottomBar = {
            if (state is ReaderUiState.Ready && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                androidx.compose.foundation.layout.Row(Modifier.navigationBarsPadding()) {
                    SpeechControls(bookId = state.bookId) { SpeechBook.Pdf(state.bookId, state.uri, page.intValue) }
                }
            }
        },
        title = title ?: "Чтение",
        onNavigationIconClick = onBackClick,
        isLoading = state == ReaderUiState.Loading,
    ) {
        when (state) {
            ReaderUiState.Loading -> Unit
            ReaderUiState.Unavailable -> Text("Книга недоступна")
            is ReaderUiState.Ready -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val fragment = remember(state) { mutableStateOf<ReaderPdfFragment?>(null) }
                    FollowPdfSpeech(fragment.value?.loadedViewer, spokenChunk(state.bookId))
                    AndroidFragment<ReaderPdfFragment>(
                        arguments = Bundle().apply {
                            putInt(ReaderPdfFragment.PAGE_INDEX, state.pageIndex)
                        },
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            colorFilter = if (darkTheme) nightPageFilter else null
                        },
                    ) { viewer ->
                        fragment.value = viewer
                        viewer.onOpened = onOpened
                        viewer.onPageChanged = { page.intValue = it; onPageChanged(it) }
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
    ReaderScreen(ReaderUiState.Unavailable, darkTheme = isSystemInDarkTheme(), onBackClick = {})
}
