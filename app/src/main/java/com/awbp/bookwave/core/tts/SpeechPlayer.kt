package com.awbp.bookwave.core.tts

import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

@UnstableApi
internal class SpeechPlayer(
    private val setPlaying: (Boolean) -> Unit,
    private val stopReading: () -> Unit,
) : SimpleBasePlayer(Looper.getMainLooper()) {
    private var item: MediaItemData? = null
    private var mode = SpeechMode.Idle
    private val commands = Player.Commands.Builder().addAll(
        Player.COMMAND_PLAY_PAUSE, Player.COMMAND_STOP, Player.COMMAND_RELEASE,
        Player.COMMAND_GET_CURRENT_MEDIA_ITEM, Player.COMMAND_GET_TIMELINE,
        Player.COMMAND_GET_METADATA, Player.COMMAND_GET_AUDIO_ATTRIBUTES,
    ).build()

    fun start(reading: Reading) {
        val metadata = MediaMetadata.Builder()
            .setTitle(reading.book.title)
            .setArtist("BookWave · ${reading.voice.label}")
            .setMediaType(MediaMetadata.MEDIA_TYPE_AUDIO_BOOK)
            .build()
        item = MediaItemData.Builder(Any())
            .setMediaItem(MediaItem.Builder().setMediaId("bookwave-reading").setMediaMetadata(metadata).build())
            .setMediaMetadata(metadata)
            .build()
        update(SpeechMode.Preparing)
    }

    fun update(value: SpeechMode) {
        mode = value
        if (value == SpeechMode.Idle) item = null
        invalidateState()
    }

    override fun getState(): State = State.Builder()
        .setAvailableCommands(commands)
        .setPlaylist(listOfNotNull(item))
        .setPlayWhenReady(mode == SpeechMode.Playing || mode == SpeechMode.Preparing,
            Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        .setPlaybackState(when (mode) {
            SpeechMode.Preparing -> Player.STATE_BUFFERING
            SpeechMode.Playing, SpeechMode.Paused -> Player.STATE_READY
            else -> Player.STATE_IDLE
        })
        .build()

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        setPlaying(playWhenReady)
        return Futures.immediateVoidFuture()
    }

    override fun handleStop(): ListenableFuture<*> {
        stopReading()
        return Futures.immediateVoidFuture()
    }

    override fun handleRelease(): ListenableFuture<*> = Futures.immediateVoidFuture()
}