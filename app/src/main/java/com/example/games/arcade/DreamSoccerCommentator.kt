package com.example.games.arcade

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * 100% offline live football stadium commentator powered by built-in Android TextToSpeech.
 * Uses zero network calls and zero extra permissions; safely falls back to silent text commentary if unavailable.
 */
class DreamSoccerCommentator(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready: Boolean = false
    private var lastSpokenAtMs: Long = 0L

    @Volatile
    var voiceEnabled: Boolean = true

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val res = tts?.setLanguage(Locale.US)
                    tts?.setSpeechRate(1.12f)
                    tts?.setPitch(1.04f)
                    ready = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                }
            }
        }
    }

    fun announce(line: String, urgent: Boolean = false) {
        if (!voiceEnabled || !ready || line.isBlank()) return
        val now = System.currentTimeMillis()
        // Prevent speech spam during fast passes while letting goals/whistles/cards cut in immediately
        if (!urgent && now - lastSpokenAtMs < 2400L) return
        lastSpokenAtMs = now
        runCatching {
            val mode = if (urgent) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(line, mode, null, "dls_$now")
        }
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
    }
}
