package com.awbp.bookwave.core.tts

import android.content.Context
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream

internal enum class Voice(val label: String, val sha: String) {
    irina("Ирина", "1fc0f54e5e084fe287c07909f2f6e0ba6d857864cf800e3ab80286a4e8233008"),
    denis("Денис", "efa4c18e0b5e32b81d1b6df36b9d312831e5d545200e27848ef926a4cd930300"),
    ruslan("Руслан", "0690b1cad01f86e8db9ba988af24898bdc1af774e23cb2e46b9c730269b6fd83");

    val model get() = "ru_RU-$name-medium"
}

@Singleton
internal class PiperVoices @Inject constructor(@ApplicationContext context: Context) {
    private val root = File(context.noBackupFilesDir, "voices")
    private val prefs = context.getSharedPreferences("speech", Context.MODE_PRIVATE)
    val lock = Mutex()

    fun selected() = Voice.entries.firstOrNull { it.name == prefs.getString("voice", null) }
    fun select(voice: Voice) = prefs.edit().putString("voice", voice.name).apply()
    fun installed() = Voice.entries.filter { File(root, it.model).isDirectory }
    suspend fun delete(voice: Voice) = lock.withLock {
        check(File(root, voice.model).deleteRecursively())
        if (selected() == voice) prefs.edit().remove("voice").apply()
    }

    suspend fun install(voice: Voice, progress: (Int) -> Unit) = lock.withLock {
        root.mkdirs()
        val destination = File(root, voice.model)
        if (destination.isDirectory) return@withLock
        val archive = File(root, "download.tmp")
        val staging = File(root, "unpacking")
        staging.deleteRecursively()
        val url = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-${voice.model}.tar.bz2"
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15000
            connection.readTimeout = 30000
            check(connection.responseCode == 200)
            val digest = MessageDigest.getInstance("SHA-256")
            connection.inputStream.buffered().use { input ->
                archive.outputStream().use { output ->
                    val buffer = ByteArray(65536)
                    var size = 0L
                    val length = connection.contentLengthLong.takeIf { it > 0 } ?: 67210684L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        size += count
                        check(size <= 75_000_000)
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                        progress((size * 100 / length).toInt().coerceAtMost(99))
                    }
                }
            }
            check(digest.digest().joinToString("") { "%02x".format(it) } == voice.sha)
            progress(100)
            val prefix = "vits-piper-${voice.model}/"
            TarArchiveInputStream(BZip2CompressorInputStream(archive.inputStream().buffered())).use { tar ->
                val buffer = ByteArray(65536)
                while (true) {
                    val entry = tar.nextEntry ?: break
                    if (!entry.isFile || !entry.name.startsWith(prefix)) continue
                    val file = File(staging, entry.name.removePrefix(prefix))
                    check(file.canonicalPath.startsWith(staging.canonicalPath + "/"))
                    file.parentFile!!.mkdirs()
                    file.outputStream().use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = tar.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                        }
                    }
                }
            }
            check(File(staging, "${voice.model}.onnx").isFile)
            check(File(staging, "tokens.txt").isFile && File(staging, "espeak-ng-data/phondata").isFile)
            check(staging.renameTo(destination))
            select(voice)
        } finally {
            connection.disconnect()
            archive.delete()
            staging.deleteRecursively()
        }
    }

    fun open(voice: Voice): OfflineTts {
        val dir = File(root, voice.model)
        check(dir.isDirectory)
        return OfflineTts(config = OfflineTtsConfig(model = OfflineTtsModelConfig(
            numThreads = 2,
            vits = OfflineTtsVitsModelConfig(
                model = File(dir, "${voice.model}.onnx").path,
                tokens = File(dir, "tokens.txt").path,
                dataDir = File(dir, "espeak-ng-data").path,
            ),
        )))
    }
}