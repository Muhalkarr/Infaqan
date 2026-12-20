package com.example.core.grounding

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Stable
class StudyTtsController internal constructor(
    private var ttsProvider: () -> TextToSpeech?
) {
    var activeItemId by mutableStateOf<String?>(null)
        internal set
    var isReady by mutableStateOf(false)
        internal set

    fun toggleSpeak(itemId: String, text: String) {
        val engine = ttsProvider() ?: return
        if (activeItemId == itemId) {
            stop()
            return
        }
        val cleanText = text.trim().take(2000)
        if (cleanText.isBlank()) return
        activeItemId = itemId
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, itemId)
    }

    fun stop() {
        ttsProvider()?.stop()
        activeItemId = null
    }
}

/**
 * Pengendali Text-to-Speech Bahasa Indonesia on-device (tanpa izin tambahan)
 * untuk membacakan kartu hafalan Fiqih & jawaban konsultasi Fatwa.
 */
@Composable
fun rememberStudyTtsController(): StudyTtsController {
    val context = LocalContext.current
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }
    val controller = remember { StudyTtsController { ttsInstance } }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = engine?.setLanguage(Locale.forLanguageTag("id-ID"))
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine?.setLanguage(Locale.getDefault())
                }
                engine?.setSpeechRate(0.95f)
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        controller.activeItemId = utteranceId
                    }

                    override fun onDone(utteranceId: String?) {
                        if (controller.activeItemId == utteranceId) controller.activeItemId = null
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (controller.activeItemId == utteranceId) controller.activeItemId = null
                    }
                })
                controller.isReady = true
            }
        }
        ttsInstance = engine
        onDispose {
            controller.stop()
            engine?.shutdown()
            ttsInstance = null
        }
    }
    return controller
}
