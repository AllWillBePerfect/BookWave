package com.awbp.bookwave.core.tts

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

internal enum class SpeechMode { Idle, Download, Preview, Preparing, Playing, Paused, Removing }

internal data class SpeechState(
    val voices: List<Voice> = emptyList(),
    val selected: Voice? = null,
    val mode: SpeechMode = SpeechMode.Idle,
    val active: Voice? = null,
    val percent: Int = 0,
    val book: SpeechBook? = null,
    val message: String? = null,
)

@HiltViewModel
internal class SpeechViewModel @Inject constructor(
    private val playback: SpeechPlayback,
    private val listening: ListeningRepository,
    private val speaker: PiperSpeaker,
    private val voices: PiperVoices,
    @ApplicationContext context: Context,
) : ViewModel() {
    private val manager = context.getSystemService(AudioManager::class.java)
    private val _state = MutableStateFlow(SpeechState())
    val state = combine(_state, playback.state) { local, remote ->
        when {
            remote == null -> local
            remote.mode == SpeechMode.Idle -> local.copy(message = remote.message)
            else -> remote
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SpeechState())
    private var task: Job? = null
    private val focus = AudioManager.OnAudioFocusChangeListener { change ->
        if (change < 0) viewModelScope.launch { stopAudio() }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) { refresh() }
    }

    private fun refresh() {
        val installed = voices.installed()
        val selected = voices.selected()?.takeIf { it in installed } ?: installed.firstOrNull()
        _state.update { it.copy(voices = installed, selected = selected) }
    }

    fun select(voice: Voice) {
        voices.select(voice)
        _state.update { it.copy(selected = voice, message = null) }
    }

    fun stopAudio() {
        if (_state.value.mode == SpeechMode.Preview) task?.cancel()
    }

    fun stop() {
        if (playback.request != null) playback.command(SpeechPlayback.STOP) else task?.cancel()
    }

    val spoken = playback.spoken

    fun nextSentence() = playback.command(SpeechPlayback.NEXT)
    fun previousSentence() = playback.command(SpeechPlayback.PREVIOUS)

    fun pauseOrResume() {
        playback.command(if (state.value.mode == SpeechMode.Paused) SpeechPlayback.RESUME else SpeechPlayback.PAUSE)
    }

    @Suppress("DEPRECATION")
    private fun runTask(mode: SpeechMode, voice: Voice, failure: String, block: suspend () -> Unit) {
        if (task?.isCompleted == false || playback.request != null) return
        playback.clearError()
        _state.update { it.copy(mode = mode, active = voice, percent = 0, message = null) }
        task = viewModelScope.launch(Dispatchers.IO) {
            var focused = false
            try {
                if (mode == SpeechMode.Preview) {
                    focused = manager.requestAudioFocus(focus, AudioManager.STREAM_MUSIC,
                        AudioManager.AUDIOFOCUS_GAIN) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
                    check(focused)
                }
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.update { it.copy(message = failure) }
            } catch (_: LinkageError) {
                _state.update { it.copy(message = "Движок озвучки недоступен на устройстве") }
            } finally {
                if (focused) manager.abandonAudioFocus(focus)
                refresh()
                _state.update { it.copy(mode = SpeechMode.Idle, active = null) }
            }
        }
    }

    fun install(voice: Voice) = runTask(SpeechMode.Download, voice, "Не удалось установить голос. Проверьте сеть и свободное место.") {
        voices.install(voice) { percent -> _state.update { it.copy(percent = percent) } }
    }

    fun delete(voice: Voice) = runTask(SpeechMode.Removing, voice, "Не удалось удалить голос") {
        voices.delete(voice)
    }

    fun preview(voice: Voice) = runTask(SpeechMode.Preview, voice, "Пример недоступен. Проверьте подключение к интернету.") {
        val player = MediaPlayer()
        try {
            player.setDataSource("https://huggingface.co/rhasspy/piper-voices/resolve/main/ru/ru_RU/${voice.name}/medium/samples/speaker_0.mp3")
            player.prepare()
            currentCoroutineContext().ensureActive()
            player.start()
            while (player.isPlaying) delay(50)
        } finally {
            player.release()
        }
    }

    fun position(bookId: String) = listening.observe(bookId)

    fun read(resume: ListeningPosition? = null, source: suspend () -> SpeechBook) {
        val voice = state.value.selected ?: return
        viewModelScope.launch {
            val book = source()
            val target = when {
                resume == null -> book
                book is SpeechBook.Pdf -> book.copy(page = resume.page ?: book.page)
                book is SpeechBook.Epub -> book.copy(start = resume.locator)
                else -> book
            }
            playback.start(target, voice, resume?.chunk ?: 0)
        }
    }

    fun previewInstalled(voice: Voice) = runTask(SpeechMode.Preview, voice, "Пример недоступен") {
        val example = "На берегу моря стоял старый дом. Вечером в его окнах зажигался свет."
        speaker.speak(voice, flowOf(SpeechChunk(example, ListeningPosition())), MutableStateFlow(false)) {}
    }
}