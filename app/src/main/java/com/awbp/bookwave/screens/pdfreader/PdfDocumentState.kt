@file:OptIn(androidx.pdf.ExperimentalPdfApi::class)

package com.awbp.bookwave.screens.pdfreader

import android.os.Build
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.pdf.PdfDocument
import androidx.pdf.SandboxedPdfLoader
import com.awbp.bookwave.screens.reader.ReaderUiState
import kotlinx.coroutines.CancellationException

internal sealed interface PdfDocumentState {
    data object Loading : PdfDocumentState
    data object Unsupported : PdfDocumentState
    data object Unavailable : PdfDocumentState
    data class Open(val document: PdfDocument, val source: ReaderUiState.Ready) : PdfDocumentState
}

@Composable
internal fun rememberPdfDocument(
    state: ReaderUiState,
    onOpened: () -> Unit,
): PdfDocumentState {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return PdfDocumentState.Unsupported
    return when (state) {
        ReaderUiState.Loading -> PdfDocumentState.Loading
        ReaderUiState.Unavailable -> PdfDocumentState.Unavailable
        is ReaderUiState.Ready -> key(state.uri) {
            val context = LocalContext.current.applicationContext
            val notifyOpened by rememberUpdatedState(onOpened)
            var result by remember { mutableStateOf<PdfDocumentState>(PdfDocumentState.Loading) }
            LaunchedEffect(state.uri) {
                val pdf = try {
                    SandboxedPdfLoader(context).openDocument(state.uri)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    result = PdfDocumentState.Unavailable
                    return@LaunchedEffect
                }
                if (pdf.pageCount > 0) {
                    result = PdfDocumentState.Open(pdf, state)
                    notifyOpened()
                } else {
                    pdf.close()
                    result = PdfDocumentState.Unavailable
                }
            }
            DisposableEffect(Unit) {
                onDispose { (result as? PdfDocumentState.Open)?.document?.close() }
            }
            result
        }
    }
}
