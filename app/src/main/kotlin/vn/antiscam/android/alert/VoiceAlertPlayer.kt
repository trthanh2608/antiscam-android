package vn.antiscam.android.alert

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Speaks Vietnamese warnings offline using Android TextToSpeech, with a ToneGenerator
 * audio fallback when the Vietnamese TTS voice pack is unavailable on the device.
 */
class VoiceAlertPlayer(context: Context) {

    private var tts: TextToSpeech? = null
    private var isReady: Boolean = false
    private var useFallbackTone: Boolean = false
    private var pendingText: String? = null
    private var stoppedByUser: Boolean = false
    private var toneGenerator: ToneGenerator? = null

    init {
        val appContext = context.applicationContext
        tts = TextToSpeech(appContext) { status ->
            if (status != TextToSpeech.SUCCESS) {
                isReady = false
                useFallbackTone = true
                flushPendingIfAllowed()
                return@TextToSpeech
            }
            val engine = tts ?: return@TextToSpeech
            val viLocale = Locale.Builder()
                .setLanguage("vi")
                .setRegion("VN")
                .build()
            val langResult = engine.setLanguage(viLocale)
            val missingVoice = langResult == TextToSpeech.LANG_MISSING_DATA ||
                langResult == TextToSpeech.LANG_NOT_SUPPORTED
            if (missingVoice) {
                useFallbackTone = true
            } else {
                engine.setSpeechRate(0.92f)
            }
            isReady = true
            flushPendingIfAllowed()
        }
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        stoppedByUser = false
        pendingText = text
        if (isReady || useFallbackTone) {
            flushPendingIfAllowed()
        }
    }

    fun stop() {
        stoppedByUser = true
        pendingText = null
        runCatching { tts?.stop() }
        runCatching { toneGenerator?.stopTone() }
    }

    fun release() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }

    private fun flushPendingIfAllowed() {
        if (stoppedByUser) return
        val text = pendingText ?: return
        pendingText = null

        if (useFallbackTone) {
            playFallbackTone()
            return
        }

        val engine = tts ?: return
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
        if (result != TextToSpeech.SUCCESS) {
            playFallbackTone()
        }
    }

    private fun playFallbackTone() {
        runCatching {
            val generator = toneGenerator ?: ToneGenerator(AudioManager.STREAM_ALARM, 90)
                .also { toneGenerator = it }
            generator.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, FALLBACK_TONE_MS)
        }
    }

    companion object {
        private const val UTTERANCE_ID = "antiscam_critical_alert"
        private const val FALLBACK_TONE_MS = 1_200
    }
}
