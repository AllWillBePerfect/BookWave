package com.awbp.bookwave.screens.reader

import android.graphics.RectF
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.os.Bundle
import android.util.SparseArray
import androidx.pdf.ExperimentalPdfApi
import androidx.pdf.PdfDocument
import androidx.pdf.view.PdfView
import androidx.pdf.viewer.fragment.PdfViewerFragment

@OptIn(ExperimentalPdfApi::class)
class ReaderPdfFragment : PdfViewerFragment() {
    private var createdViewer: PdfView? = null
    internal var loadedViewer by mutableStateOf<PdfView?>(null)
        private set
    var onOpened: (() -> Unit)? = null

    override fun onLoadDocumentSuccess(document: PdfDocument) {
        super.onLoadDocumentSuccess(document)
        loadedViewer = createdViewer
        onOpened?.invoke()
    }

    var onPageChanged: ((Int) -> Unit)? = null

    private var currentPage = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        currentPage = savedInstanceState?.getInt(PAGE_INDEX) ?: requireArguments().getInt(PAGE_INDEX)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(PAGE_INDEX, currentPage)
    }

    @OptIn(ExperimentalPdfApi::class)
    override fun onPdfViewCreated(pdfView: PdfView) {
        super.onPdfViewCreated(pdfView)
        createdViewer = pdfView
        var pendingPage = currentPage
        var requested = false
        pdfView.addOnViewportChangedListener(object : PdfView.OnViewportChangedListener {
            override fun onViewportChanged(
                firstVisiblePage: Int,
                visiblePagesCount: Int,
                pageLocations: SparseArray<RectF>,
                zoomLevel: Float,
            ) {
                val count = pdfView.pdfDocument?.pageCount ?: return
                if (count == 0 || visiblePagesCount == 0 || pageLocations.size() == 0) return

                val index = (0 until pageLocations.size()).maxBy { position ->
                    val rect = pageLocations.valueAt(position)
                    val height = minOf(rect.bottom, pdfView.height.toFloat()) - maxOf(rect.top, 0f)
                    val width = minOf(rect.right, pdfView.width.toFloat()) - maxOf(rect.left, 0f)
                    height.coerceAtLeast(0f) * width.coerceAtLeast(0f)
                }
                val page = pageLocations.keyAt(index)
                if (pendingPage > 0) {
                    pendingPage = pendingPage.coerceAtMost(count - 1)
                    if (page == pendingPage) {
                        pendingPage = 0
                    } else if (!requested) {
                        requested = true
                        pdfView.post {
                            if (pdfView.isAttachedToWindow && pendingPage > 0) {
                                pdfView.scrollToPage(pendingPage)
                            }
                        }
                    } else if (pendingPage in firstVisiblePage until firstVisiblePage + visiblePagesCount) {
                        pendingPage = 0
                    }
                    return
                }
                if (page in 0 until count && page != currentPage) {
                    currentPage = page
                    onPageChanged?.invoke(page)
                }
            }
        })
    }

    override fun onDestroyView() {
        createdViewer = null
        loadedViewer = null
        onOpened = null
        onPageChanged = null
        super.onDestroyView()
    }

    companion object {
        const val PAGE_INDEX = "page_index"
    }
}
