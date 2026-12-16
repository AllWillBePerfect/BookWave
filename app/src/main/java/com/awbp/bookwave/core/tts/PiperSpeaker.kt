package com.awbp.bookwave.core.tts

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import javax.inject.Inject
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

internal class PiperSpeaker @Inject constructor(private val voices: PiperVoices) {
    suspend fun speak(
        voice: Voice,
        text: Flow<String>,
        paused: StateFlow<Boolean>,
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
                    text.speechChunks().map { engine.generate(it).samples }.buffer(1).collect { samples ->
                        if (samples.isEmpty()) return@collect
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
                    while ((track.playbackHeadPosition.toLong() and 0xffffffffL) < frames) {
                        checkPlayback()
                        delay(25)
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