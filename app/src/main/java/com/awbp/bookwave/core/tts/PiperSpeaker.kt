package com.awbp.bookwave.core.tts

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ConcurrentLinkedQueue
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.withLock

internal class NoSpeechText : Exception()

internal class PlaybackMarkers<T> {
    private data class Marker<T>(val frame: Long, val position: T)
    private val pending = ConcurrentLinkedQueue<Marker<T>>()

    fun enqueue(frame: Long, position: T) {
        pending.add(Marker(frame, position))
    }

    // AudioTrack counts frames already consumed. The next fragment may only be queued.
    fun consumed(frames: Long): T? {
        var latest: T? = null
        while (true) {
            val marker = pending.peek() ?: break
            if (marker.frame >= frames) break
            latest = pending.remove().position
        }
        return latest
    }
}

internal class PiperSpeaker @Inject constructor(private val voices: PiperVoices) {
    suspend fun speak(
        voice: Voice,
        text: Flow<SpeechChunk>,
        paused: StateFlow<Boolean>,
        onPosition: suspend (SpeechChunk) -> Unit = {},
        onReady: () -> Unit,
    ) {
        voices.lock.withLock {
            val engine = voices.open(voice)
            try {
                val rate = engine.sampleRate()
                val channel = AudioFormat.CHANNEL_OUT_MONO
                val encoding = AudioFormat.ENCODING_PCM_FLOAT
                val track = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(encoding)
                        .setChannelMask(channel).build())
                    .setBufferSizeInBytes(maxOf(rate / 4 * Float.SIZE_BYTES, AudioTrack.getMinBufferSize(rate, channel, encoding)))
                    .build()
                try {
                    var frames = 0L
                    suspend fun checkPlayback() {
                        currentCoroutineContext().ensureActive()
                        if (paused.value) {
                            track.pause()
                            paused.first { !it }
                            track.play()
                        }
                    }
                    val markers = PlaybackMarkers<SpeechChunk>()
                    fun played() = track.playbackHeadPosition.toLong() and 0xffffffffL
                    suspend fun checkpoint() {
                        markers.consumed(played())?.let { withContext(NonCancellable) { onPosition(it) } }
                    }
                    coroutineScope {
                        val monitor = launch {
                            try {
                                while (true) {
                                    checkpoint()
                                    delay(100)
                                }
                            } finally {
                                checkpoint()
                            }
                        }
                        try {
                            text.map { it to engine.generate(it.text).samples }
                                .buffer(1).collect { (position, samples) ->
                                if (samples.isEmpty()) return@collect
                                markers.enqueue(frames, position)
                                if (frames == 0L) {
                                    track.play()
                                    onReady()
                                }
                                var offset = 0
                                while (offset < samples.size) {
                                    checkPlayback()
                                    val count = track.write(samples, offset, minOf(2048, samples.size - offset),
                                        AudioTrack.WRITE_NON_BLOCKING)
                                    check(count >= 0)
                                    if (count == 0) delay(15)
                                    offset += count
                                    frames += count
                                }
                            }
                            if (frames == 0L) throw NoSpeechText()
                            while (played() < frames) {
                                checkPlayback()
                                delay(25)
                            }
                        } finally {
                            monitor.cancel()
                        }
                    }
                } finally {
                    track.release()
                }
            } finally {
                engine.release()
            }
        }
    }
}