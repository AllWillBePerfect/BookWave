package com.awbp.bookwave.core.tts

import android.content.Context
import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class PiperTest {
    @Test
    fun downloadsAndSpeaksRussian() {
        // Opt in explicitly because the official voice package is about 67 MB.
        assumeTrue(InstrumentationRegistry.getArguments().getString("downloadVoice") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "piper-test-${System.nanoTime()}")
        val voices = PiperVoices(object : ContextWrapper(context) {
            override fun getNoBackupFilesDir() = directory
            override fun getSharedPreferences(name: String, mode: Int) =
                context.getSharedPreferences("test-$name", Context.MODE_PRIVATE)
        })
        try {
            runBlocking(Dispatchers.IO) {
                voices.install(Voice.irina) {}
                assertTrue(Voice.irina in voices.installed())
                val engine = voices.open(Voice.irina)
                try {
                    val audio = engine.generate("На берегу моря стоял старый дом.")
                    assertTrue(audio.samples.size > audio.sampleRate / 2)
                    assertTrue(audio.samples.any { it > 0.01f })
                } finally {
                    engine.release()
                }
                voices.delete(Voice.irina)
                assertTrue(voices.installed().isEmpty())
            }
        } finally {
            directory.deleteRecursively()
        }
    }
}