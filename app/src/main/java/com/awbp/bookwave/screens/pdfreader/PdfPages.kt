@file:OptIn(androidx.pdf.ExperimentalPdfApi::class)

package com.awbp.bookwave.screens.pdfreader

import android.graphics.RectF
import android.util.SparseArray
import android.view.GestureDetector
import android.view.MotionEvent
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.viewinterop.AndroidView
import androidx.pdf.PdfDocument
import androidx.pdf.view.PdfView
import com.awbp.bookwave.core.model.PageTheme

private val nightFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    -0.84f, 0f, 0f, 0f, 238f,
    0f, -0.84f, 0f, 0f, 238f,
    0f, 0f, -0.84f, 0f, 238f,
    0f, 0f, 0f, 1f, 0f,
)))

private val oledFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    -1f, 0f, 0f, 0f, 255f,
    0f, -1f, 0f, 0f, 255f,
    0f, 0f, -1f, 0f, 255f,
    0f, 0f, 0f, 1f, 0f,
)))

private val sepiaFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    0.79f, 0f, 0f, 0f, 45f,
    0f, 0.76f, 0f, 0f, 35f,
    0f, 0f, 0.66f, 0f, 24f,
    0f, 0f, 0f, 1f, 0f,
)))

internal fun Modifier.pageColors(theme: PageTheme) = graphicsLayer {
    colorFilter = when (theme) {
        PageTheme.DARK -> nightFilter
        PageTheme.OLED -> oledFilter
        PageTheme.SEPIA -> sepiaFilter
        PageTheme.LIGHT, PageTheme.SYSTEM -> null
    }
}

@Composable
internal fun PdfPages(
    document: PdfDocument,
    initialPage: Int,
    spread: Boolean,
    spacingDp: Int,
    theme: PageTheme,
    onTap: () -> Unit,
    onPage: (Int) -> Unit,
    onView: (PdfView?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tap by rememberUpdatedState(onTap)
    val report by rememberUpdatedState(onPage)
    val spacingPx = with(LocalDensity.current) { spacingDp.dp.roundToPx() }
    AndroidView(
        modifier = modifier.pageColors(theme),
        update = {
            it.horizontalPageSpacing = spacingPx
            it.verticalPageSpacing = spacingPx
        },
        factory = { context ->
            val viewer = PdfView(context).apply {
                pagesPerRow = if (spread) 2 else 1
                horizontalPageSpacing = spacingPx
                verticalPageSpacing = spacingPx
            }
            val detector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
                override fun onDown(e: MotionEvent) = true
                override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                    if (viewer.isAttachedToWindow) tap()
                    return true
                }
            })
            viewer.setOnTouchListener { _, event ->
                detector.onTouchEvent(event)
                false
            }
            viewer.addOnViewportChangedListener(object : PdfView.OnViewportChangedListener {
                private var restoring = initialPage > 0
                override fun onViewportChanged(
                    firstVisiblePage: Int,
                    visiblePagesCount: Int,
                    pageLocations: SparseArray<RectF>,
                    zoomLevel: Float,
                ) {
                    if (visiblePagesCount == 0 || pageLocations.size() == 0) return
                    if (restoring) {
                        if (initialPage !in firstVisiblePage until firstVisiblePage + visiblePagesCount) return
                        restoring = false
                        return
                    }
                    val index = (0 until pageLocations.size()).maxBy { i ->
                        val rect = pageLocations.valueAt(i)
                        val h = minOf(rect.bottom, viewer.height.toFloat()) - maxOf(rect.top, 0f)
                        val w = minOf(rect.right, viewer.width.toFloat()) - maxOf(rect.left, 0f)
                        h.coerceAtLeast(0f) * w.coerceAtLeast(0f)
                    }
                    val page = pageLocations.keyAt(index)
                    if (page in 0 until document.pageCount) report(page)
                }
            })
            viewer.pdfDocument = document
            if (initialPage > 0) viewer.post {
                if (viewer.isAttachedToWindow) viewer.scrollToPage(initialPage)
            }
            onView(viewer)
            viewer
        },
        onRelease = {
            it.pdfDocument = null
            onView(null)
        },
    )
}
