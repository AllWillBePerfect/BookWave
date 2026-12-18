package com.awbp.bookwave.screens.pdfreader

import android.util.Size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import com.awbp.bookwave.core.tts.SpeechChunk
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.pdf.PdfDocument
import com.awbp.bookwave.core.model.PageTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
internal fun HorizontalPdfPages(
    spoken: SpeechChunk?,
    document: PdfDocument,
    initialPage: Int,
    spacingDp: Int,
    theme: PageTheme,
    onTap: () -> Unit,
    onPage: (Int) -> Unit,
    onSeekReady: (((Int) -> Unit)?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pager = rememberPagerState(initialPage = initialPage) { document.pageCount }
    var highlight by remember(document) { mutableStateOf<PdfSpeechHighlight?>(null) }
    LaunchedEffect(document, spoken) {
        val page = spoken?.position?.page
        if (spoken == null || page == null || page !in 0 until document.pageCount) {
            highlight = null
            return@LaunchedEffect
        }
        if (highlight?.page != page) highlight = null
        if (pager.currentPage != page) pager.scrollToPage(page)
        highlight = findSpeechHighlight(document, spoken)
    }
    val scope = rememberCoroutineScope()
    val report by rememberUpdatedState(onPage)
    DisposableEffect(pager) {
        onSeekReady { target -> scope.launch { pager.scrollToPage(target) } }
        onDispose { onSeekReady(null) }
    }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { report(it) }
    }
    HorizontalPager(
        state = pager,
        modifier = modifier,
        pageSpacing = spacingDp.dp,
    ) { index ->
        PdfPageImage(document, index, theme, onTap, highlight?.takeIf { it.page == index })
    }
}

@Composable
private fun PdfPageImage(document: PdfDocument, index: Int, theme: PageTheme, onTap: () -> Unit, highlight: PdfSpeechHighlight?) {
    val tap by rememberUpdatedState(onTap)
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.Center) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        if (width <= 0 || height <= 0) return@BoxWithConstraints
        var image by remember(document, index, width) { mutableStateOf<ImageBitmap?>(null) }
        var failed by remember(document, index, width) { mutableStateOf(false) }
        var attempt by remember { mutableIntStateOf(0) }
        LaunchedEffect(document, index, width, attempt) {
            failed = false
            try {
                image = withContext(Dispatchers.IO) {
                    val info = document.getPageInfo(index)
                    // Bound the longest side even for unusually tall scanned pages.
                    val scale = minOf(width * 1.5f / info.width, 2400f / maxOf(info.width, info.height))
                    val size = Size(
                        (info.width * scale).roundToInt().coerceAtLeast(1),
                        (info.height * scale).roundToInt().coerceAtLeast(1),
                    )
                    document.getPageBitmapSource(index).use { it.getBitmap(size).asImageBitmap() }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
            }
        }

        val bitmap = image
        if (bitmap == null) {
            if (failed) {
                TextButton(onClick = { attempt++ }) { Text("Загрузить страницу ещё раз") }
            } else {
                CircularProgressIndicator()
            }
            return@BoxWithConstraints
        }

        var zoom by remember(index) { mutableFloatStateOf(1f) }
        var offset by remember(index, width, height) { mutableStateOf(Offset.Zero) }
        val fit = minOf(width.toFloat() / bitmap.width, height.toFloat() / bitmap.height)
        val transform = rememberTransformableState { factor, pan, _ ->
            zoom = (zoom * factor).coerceIn(1f, 4f)
            val limitX = ((bitmap.width * fit * zoom - width) / 2).coerceAtLeast(0f)
            val limitY = ((bitmap.height * fit * zoom - height) / 2).coerceAtLeast(0f)
            offset = Offset(
                (offset.x + pan.x).coerceIn(-limitX, limitX),
                (offset.y + pan.y).coerceIn(-limitY, limitY),
            )
        }
        Image(
            bitmap = bitmap,
            contentDescription = "Страница ${index + 1}",
            modifier = Modifier.fillMaxSize()
                .pointerInput(index) {
                    detectTapGestures(
                        onTap = { tap() },
                        onDoubleTap = {
                            zoom = if (zoom > 1f) 1f else 2f
                            offset = Offset.Zero
                        },
                    )
                }
                .transformable(state = transform, canPan = { zoom > 1f })
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = offset.x
                    translationY = offset.y
                }
                .drawWithContent {
                    drawContent()
                    if (highlight != null) {
                        val scaleX = bitmap.width * fit / highlight.width
                        val scaleY = bitmap.height * fit / highlight.height
                        val left = (size.width - bitmap.width * fit) / 2
                        val top = (size.height - bitmap.height * fit) / 2
                        for (rect in highlight.bounds) {
                            drawRect(
                                Color(SPEECH_COLOR),
                                Offset(left + rect.left * scaleX, top + rect.top * scaleY),
                                androidx.compose.ui.geometry.Size(rect.width() * scaleX, rect.height() * scaleY),
                            )
                        }
                    }
                }
                .pageColors(theme),
        )
    }
}
