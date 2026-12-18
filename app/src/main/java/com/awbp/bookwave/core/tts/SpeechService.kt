package com.awbp.bookwave.core.tts

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.awbp.bookwave.MainActivity
import com.awbp.bookwave.core.library.BookLibraryRepository
import com.awbp.bookwave.core.library.EpubEngine
import com.awbp.bookwave.core.model.AppResult
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.flow

@AndroidEntryPoint
@UnstableApi
internal class SpeechService : MediaSessionService() {
    @Inject lateinit var playback: SpeechPlayback
    @Inject lateinit var listening: ListeningRepository
    @Inject lateinit var speaker: PiperSpeaker
    @Inject lateinit var library: BookLibraryRepository
    @Inject lateinit var epub: EpubEngine

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val player = SpeechPlayer(::setPlaying, ::finishReading)
    private lateinit var session: MediaSession
    private var readingJob: Job? = null
    private val paused = MutableStateFlow(false)
    private val history = ArrayDeque<SpeechChunk>()
    private var generation = 0
    private var ready = false
    private var resumeAfterFocus = false
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private val wake by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BookWave:Speech")
            .apply { setReferenceCounted(false) }
    }
    private val focus = AudioManager.OnAudioFocusChangeListener { change ->
        scope.launch {
            if (change == AudioManager.AUDIOFOCUS_GAIN && resumeAfterFocus) {
                resumeAfterFocus = false
                changeMode(if (ready) SpeechMode.Playing else SpeechMode.Preparing)
            } else if (change < 0 && readingJob != null) {
                resumeAfterFocus = change != AudioManager.AUDIOFOCUS_LOSS && !paused.value
                changeMode(SpeechMode.Paused)
            }
        }
    }
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) setPlaying(false)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val openApp = PendingIntent.getActivity(this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        session = MediaSession.Builder(this, player).setSessionActivity(openApp).build()
        addSession(session)
        ContextCompat.registerReceiver(this, noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            SpeechPlayback.START -> startReading()
            SpeechPlayback.PAUSE -> setPlaying(false)
            SpeechPlayback.RESUME -> setPlaying(true)
            SpeechPlayback.NEXT -> seekSentence(true)
            SpeechPlayback.PREVIOUS -> seekSentence(false)
            SpeechPlayback.STOP -> finishReading()
            else -> return super.onStartCommand(intent, flags, startId)
        }
        if (playback.request == null) stopSelf(startId)
        return START_NOT_STICKY
    }

    private fun text(book: SpeechBook) = when (book) {
        is SpeechBook.Pdf -> pdfText(book.uri, book.page)
        is SpeechBook.Epub -> flow {
            val source = (library.epubSource(book.id) as? AppResult.Success)?.value
            val publication = epub.open(requireNotNull(source).file)
            try {
                emitAll(epubText(publication, book.start))
            } finally {
                publication.close()
            }
        }
    }

    private fun startReading() {
        val reading = playback.request ?: return
        if (readingJob != null) return
        history.clear()
        ready = false
        paused.value = false
        player.start(reading)
        onUpdateNotification(session, true)
        if (!requestFocus()) {
            finishReading("Другое приложение использует звук")
            return
        }
        playFrom(reading, reading.book, reading.skip, 0)
    }

    private fun seekSentence(forward: Boolean) {
        val reading = playback.request ?: return
        if (history.isEmpty()) return
        if (!forward && history.size > 1) history.removeLast()
        val target = history.last()
        val book = when (val book = reading.book) {
            is SpeechBook.Pdf -> book.copy(page = target.position.page ?: return)
            is SpeechBook.Epub -> book.copy(start = target.position.locator)
        }
        if (paused.value && !requestFocus()) return
        resumeAfterFocus = false
        readingJob?.cancel()
        playFrom(reading, book, target.position.chunk, target.sentence + if (forward) 1 else 0)
    }

    private fun playFrom(reading: Reading, book: SpeechBook, skip: Int, sentence: Int) {
        val token = ++generation
        ready = false
        changeMode(SpeechMode.Preparing)
        readingJob = scope.launch {
            val error = try {
                withContext(Dispatchers.IO) {
                    val phrases = when (book) {
                        is SpeechBook.Pdf -> text(book).speechChunks().sentences().dropWhile {
                            it.position.page == book.page && it.position.chunk < skip
                        }
                        is SpeechBook.Epub -> text(book).speechChunks(skip).sentences()
                    }
                    speaker.speak(
                        reading.voice,
                        phrases.drop(sentence),
                        paused,
                        onPosition = { chunk ->
                            withContext(Dispatchers.Main.immediate) {
                                if (generation == token && playback.request === reading) {
                                    if (history.lastOrNull() != chunk) history.addLast(chunk)
                                    if (history.size > 128) history.removeFirst()
                                    playback.announce(book.id, chunk)
                                }
                            }
                            try {
                                listening.save(book.id, chunk.position)
                            } catch (error: android.database.sqlite.SQLiteException) {
                                android.util.Log.w("SpeechService", "Cannot save listening position", error)
                            }
                        },
                    ) {
                        scope.launch {
                            if (generation == token && playback.request === reading) {
                                ready = true
                                if (!paused.value) changeMode(SpeechMode.Playing)
                            }
                        }
                    }
                    listening.clear(reading.book.id)
                }
                null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: NoSpeechText) {
                if (sentence > 0) {
                    listening.clear(book.id)
                    null
                } else "Нет текста для чтения. Для сканов требуется распознавание."
            } catch (_: LinkageError) {
                "Движок озвучки недоступен на устройстве"
            } catch (error: Exception) {
                android.util.Log.e("SpeechService", "Playback failed: ${error.javaClass.simpleName}")
                "Не удалось озвучить книгу"
            }
            if (generation == token && playback.request === reading) finishReading(error)
        }
    }

    @Suppress("DEPRECATION")
    private fun requestFocus() = audio.requestAudioFocus(focus, AudioManager.STREAM_MUSIC,
        AudioManager.AUDIOFOCUS_GAIN) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED

    @Suppress("DEPRECATION")
    private fun setPlaying(play: Boolean) {
        if (readingJob == null) return
        resumeAfterFocus = false
        if (play) {
            if (requestFocus()) changeMode(if (ready) SpeechMode.Playing else SpeechMode.Preparing)
        } else {
            changeMode(SpeechMode.Paused)
            audio.abandonAudioFocus(focus)
        }
    }

    private fun changeMode(mode: SpeechMode) {
        paused.value = mode == SpeechMode.Paused
        if (paused.value) {
            if (wake.isHeld) wake.release()
        } else if (!wake.isHeld) wake.acquire()
        playback.publish(mode)
        player.update(mode)
    }

    private fun finishReading() = finishReading(null)

    @Suppress("DEPRECATION")
    private fun finishReading(error: String?) {
        resumeAfterFocus = false
        generation++
        history.clear()
        readingJob?.cancel()
        readingJob = null
        audio.abandonAudioFocus(focus)
        if (wake.isHeld) wake.release()
        playback.finish(error)
        player.update(SpeechMode.Idle)
        stopSelf()
    }

    override fun onDestroy() {
        unregisterReceiver(noisy)
        if (readingJob != null) finishReading()
        scope.cancel()
        session.release()
        player.release()
        super.onDestroy()
    }
}