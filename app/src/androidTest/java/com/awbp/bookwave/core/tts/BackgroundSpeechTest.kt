package com.awbp.bookwave.core.tts

import android.content.ComponentName
import android.net.Uri
import android.os.PowerManager
import androidx.lifecycle.ViewModelProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.awbp.bookwave.MainActivity
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assume.assumeTrue
import org.junit.Test

@UnstableApi
class BackgroundSpeechTest {
    @Test
    fun playsAfterActivityClosesAndAcceptsMediaCommands() {
        // Only run on a dedicated emulator with an installed voice.
        assumeTrue(InstrumentationRegistry.getArguments().getString("backgroundSpeech") == "true")
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val file = File.createTempFile("speech", ".pdf", context.cacheDir)
        fun shell(command: String) {
            instrumentation.uiAutomation.executeShellCommand(command).use {
                android.os.ParcelFileDescriptor.AutoCloseInputStream(it).use { input -> input.readBytes() }
            }
        }
        try {
            PDDocument().use { document ->
                repeat(12) {
                    val page = PDPage()
                    document.addPage(page)
                    PDPageContentStream(document, page).use {
                        it.beginText()
                        it.setFont(PDType1Font.HELVETICA, 12f)
                        it.newLineAtOffset(50f, 600f)
                        it.showText("One two three four five six seven eight nine ten.")
                        it.endText()
                    }
                }
                document.save(file)
            }
            runBlocking {
                val scenario = ActivityScenario.launch(MainActivity::class.java)
                lateinit var vm: SpeechViewModel
                scenario.onActivity { vm = ViewModelProvider(it)[SpeechViewModel::class.java] }
                val collector = launch { vm.state.collect {} }
                try {
                    withTimeout(10000) { vm.state.first { it.selected != null } }
                    scenario.onActivity { vm.read { SpeechBook.Pdf("test-book", Uri.fromFile(file), 0) } }
                    withTimeout(30000) { vm.state.first { it.mode == SpeechMode.Playing || it.message != null } }
                    check(vm.state.value.mode == SpeechMode.Playing) { vm.state.value.toString() }
                } finally {
                    collector.cancel()
                    scenario.close()
                }
                val token = SessionToken(context, ComponentName(context, SpeechService::class.java))
                val controller = withContext(Dispatchers.Main) {
                    MediaController.Builder(context, token).buildAsync()
                }.get(10, TimeUnit.SECONDS)
                try {
                    shell("input keyevent KEYCODE_SLEEP")
                    delay(1500)
                    check(!context.getSystemService(PowerManager::class.java).isInteractive)
                    withContext(Dispatchers.Main) { check(controller.isPlaying) }
                    shell("cmd media_session dispatch pause")
                    delay(1000)
                    withContext(Dispatchers.Main) { check(!controller.playWhenReady) }
                    shell("cmd media_session dispatch play")
                    delay(1000)
                    withContext(Dispatchers.Main) { check(controller.isPlaying) }
                } finally {
                    withContext(Dispatchers.Main) {
                        controller.stop()
                        controller.release()
                    }
                    shell("input keyevent KEYCODE_WAKEUP")
                }
            }
        } finally {
            file.delete()
        }
    }
}