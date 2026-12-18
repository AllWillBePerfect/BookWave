@file:OptIn(androidx.pdf.ExperimentalPdfApi::class)

package com.awbp.bookwave.screens.pdfreader

import androidx.compose.runtime.*
import com.awbp.bookwave.core.tts.SpeechBook
import com.awbp.bookwave.core.ui.reader.SpeechControls
import com.awbp.bookwave.core.ui.reader.spokenChunk
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.pdf.view.PdfView
import com.awbp.bookwave.core.model.ReadingMode
import com.awbp.bookwave.screens.reader.ReaderUiAction
import com.awbp.bookwave.screens.reader.ReaderViewModel

@Composable
fun PdfReaderRoute(
    settingsViewModel: ReaderSettingsViewModel = hiltViewModel(),
    onBackClick: () -> Unit,
    viewModel: ReaderViewModel = hiltViewModel(),
    bookmarksViewModel: BookmarksViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bookmarks by bookmarksViewModel.uiState.collectAsStateWithLifecycle()
    val settings by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val preferences = settings.preferences
    val documentState = rememberPdfDocument(state) { viewModel.onAction(ReaderUiAction.Opened) }
    val spoken = spokenChunk((documentState as? PdfDocumentState.Open)?.source?.bookId)
    val pdf = (documentState as? PdfDocumentState.Open)?.document
    var viewer by remember(pdf) { mutableStateOf<PdfView?>(null) }
    var horizontalSeek by remember(pdf) { mutableStateOf<((Int) -> Unit)?>(null) }
    var page by rememberSaveable { mutableStateOf<Int?>(null) }
    val screenState = when (documentState) {
        PdfDocumentState.Unsupported -> PdfScreenState.Unsupported
        PdfDocumentState.Unavailable -> PdfScreenState.Unavailable
        PdfDocumentState.Loading -> PdfScreenState.Loading
        is PdfDocumentState.Open -> {
            val source = documentState.source
            val count = documentState.document.pageCount
            if (preferences == null) PdfScreenState.Loading else PdfScreenState.Ready(
                title = source.uri.lastPathSegment?.removeSuffix(".pdf") ?: "Чтение",
                page = (page ?: source.pageIndex).coerceIn(0, count - 1),
                pageCount = count,
            )
        }
    }

    PdfReaderScreen(
        state = screenState,
        bookmarks = bookmarks,
        speech = {
            val source = (documentState as? PdfDocumentState.Open)?.source
            if (source != null && screenState is PdfScreenState.Ready) {
                SpeechControls(bookId = source.bookId, compact = true) { SpeechBook.Pdf(source.bookId, source.uri, screenState.page) }
            }
        },
        onBookmarkAction = bookmarksViewModel::onAction,
        readerSettings = settings,
        onSettingsAction = settingsViewModel::onAction,
        onBackClick = onBackClick,
        onSeek = { target ->
            if (preferences?.readingMode == ReadingMode.HORIZONTAL) horizontalSeek?.invoke(target)
            else viewer?.scrollToPage(target)
        },
    ) { modifier, theme, onTap ->
        if (pdf != null && screenState is PdfScreenState.Ready) {
            val options = requireNotNull(preferences)
            val report: (Int) -> Unit = {
                page = it
                viewModel.onAction(ReaderUiAction.PageChanged(it))
            }
            key(options.readingMode) {
                if (options.readingMode == ReadingMode.HORIZONTAL) {
                    HorizontalPdfPages(
                        spoken = spoken,
                        document = pdf,
                        initialPage = screenState.page,
                        spacingDp = options.pageSpacingDp,
                        theme = theme,
                        onTap = onTap,
                        onPage = report,
                        onSeekReady = { horizontalSeek = it },
                        modifier = modifier,
                    )
                } else {
                    FollowPdfSpeech(viewer, spoken)
                    PdfPages(
                        document = pdf,
                        initialPage = screenState.page,
                        spread = options.readingMode == ReadingMode.SPREAD,
                        spacingDp = options.pageSpacingDp,
                        theme = theme,
                        onTap = onTap,
                        onPage = report,
                        onView = { viewer = it },
                        modifier = modifier,
                    )
                }
            }
        }
    }
}
