@file:OptIn(androidx.pdf.ExperimentalPdfApi::class)

package com.awbp.bookwave.screens.pdfreader

import android.os.Build
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.pdf.PdfDocument
import androidx.pdf.SandboxedPdfLoader
import androidx.pdf.view.PdfView
import com.awbp.bookwave.screens.reader.ReaderUiState
import com.awbp.bookwave.screens.reader.ReaderViewModel
import kotlinx.coroutines.CancellationException

@Composable
fun PdfReaderRoute(
    darkTheme: Boolean,
    onBackClick: () -> Unit,
    viewModel: ReaderViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val ready = state as? ReaderUiState.Ready
    val context = LocalContext.current.applicationContext
    var document by remember(ready?.uri) { mutableStateOf<PdfDocument?>(null) }
    var failed by remember(ready?.uri) { mutableStateOf(false) }
    val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
    LaunchedEffect(ready) {
        if (ready == null || !supported) return@LaunchedEffect
        try {
            val pdf = SandboxedPdfLoader(context).openDocument(ready.uri)
            if (pdf.pageCount > 0) {
                document = pdf
                viewModel.onOpened()
            } else {
                pdf.close()
                failed = true
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            failed = true
        }
    }
    DisposableEffect(ready?.uri) {
        onDispose { document?.close() }
    }

    val pdf = document
    var viewer by remember(ready?.uri) { mutableStateOf<PdfView?>(null) }
    var page by rememberSaveable { mutableStateOf<Int?>(null) }
    val screenState = when {
        !supported -> PdfScreenState.Unsupported
        failed || state == ReaderUiState.Unavailable -> PdfScreenState.Unavailable
        ready == null || pdf == null -> PdfScreenState.Loading
        else -> PdfScreenState.Ready(
            title = ready.uri.lastPathSegment?.removeSuffix(".pdf") ?: "Чтение",
            page = (page ?: ready.pageIndex).coerceIn(0, pdf.pageCount - 1),
            pageCount = pdf.pageCount,
        )
    }

    PdfReaderScreen(
        state = screenState,
        darkTheme = darkTheme,
        onBackClick = onBackClick,
        onSeek = { viewer?.scrollToPage(it) },
    ) { modifier, night, onTap ->
        if (pdf != null && screenState is PdfScreenState.Ready) {
            PdfPages(
                document = pdf,
                initialPage = screenState.page,
                night = night,
                onTap = onTap,
                onPage = {
                    page = it
                    viewModel.onPageChanged(it)
                },
                onView = { viewer = it },
                modifier = modifier,
            )
        }
    }
}
