@file:OptIn(androidx.pdf.ExperimentalPdfApi::class)

package com.awbp.bookwave.screens.pdfreader

import android.graphics.RectF
import android.util.SparseArray
import android.view.GestureDetector
import android.view.MotionEvent
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.viewinterop.AndroidView
import androidx.pdf.PdfDocument
import androidx.pdf.view.PdfView

private val nightFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    -0.84f, 0f, 0f, 0f, 238f,
    0f, -0.84f, 0f, 0f, 238f,
    0f, 0f, -0.84f, 0f, 238f,
    0f, 0f, 0f, 1f, 0f,
)))

@Composable
internal fun PdfPages(
    document: PdfDocument,
    initialPage: Int,
    night: Boolean,
    onTap: () -> Unit,
    onPage: (Int) -> Unit,
    onView: (PdfView?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tap by rememberUpdatedState(onTap)
    val report by rememberUpdatedState(onPage)
    AndroidView(
        modifier = modifier.graphicsLayer { colorFilter = if (night) nightFilter else null },
        factory = { context ->
            val viewer = PdfView(context)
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
