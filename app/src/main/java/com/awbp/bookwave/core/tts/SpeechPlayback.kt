package com.awbp.bookwave.core.tts

import android.content.Context
import android.content.Intent
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.readium.r2.shared.publication.Locator

internal sealed interface SpeechBook {
    val id: String
    val title: String

    data class Pdf(override val id: String, val uri: Uri, val page: Int) : SpeechBook {
        override val title = uri.lastPathSegment?.substringBeforeLast('.') ?: "PDF"
    }

    data class Epub(override val id: String, override val title: String, val start: Locator?) : SpeechBook
}

internal data class Reading(val book: SpeechBook, val voice: Voice, val skip: Int)

@Singleton
internal class SpeechPlayback @Inject constructor(@ApplicationContext private val context: Context) {
    private val _spoken = MutableStateFlow<Pair<String, SpeechChunk>?>(null)
    val spoken = _spoken.asStateFlow()

    fun announce(bookId: String, chunk: SpeechChunk) {
        _spoken.value = bookId to chunk
    }

    private val _state = MutableStateFlow<SpeechState?>(null)
    val state = _state.asStateFlow()
    var request: Reading? = null
        private set

    fun start(book: SpeechBook, voice: Voice, skip: Int = 0) {
        if (request != null) return
        request = Reading(book, voice, skip)
        publish(SpeechMode.Preparing)
        command(START)
    }

    fun command(action: String) {
        if (request == null) return
        try {
            context.startService(Intent(context, SpeechService::class.java).setAction(action))
        } catch (_: IllegalStateException) {
            if (action == START) finish("Не удалось запустить чтение")
        }
    }

    fun publish(mode: SpeechMode) {
        val reading = request ?: return
        _state.value = SpeechState(mode = mode, active = reading.voice, book = reading.book)
    }

    fun finish(error: String? = null) {
        _spoken.value = null
        request = null
        _state.value = error?.let { SpeechState(message = it) }
    }

    fun clearError() {
        if (request == null) _state.value = null
    }

    companion object {
        const val START = "com.awbp.bookwave.READ"
        const val PAUSE = "com.awbp.bookwave.PAUSE"
        const val RESUME = "com.awbp.bookwave.RESUME"
        const val NEXT = "com.awbp.bookwave.NEXT"
        const val PREVIOUS = "com.awbp.bookwave.PREVIOUS"
        const val STOP = "com.awbp.bookwave.STOP"
    }
}