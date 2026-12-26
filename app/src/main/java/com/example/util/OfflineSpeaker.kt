package com.example.util

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

class OfflineSpeaker(context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady: Boolean = false
    private var pendingUtterance: Pair<String, Locale>? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = status == TextToSpeech.SUCCESS
            if (isReady) {
                pendingUtterance?.let { (text, locale) ->
                    pendingUtterance = null
                    speakInternal(text, locale)
                }
            }
        }
    }

    fun speakEnglish(text: String, flush: Boolean = true, rate: Float = 0.92f) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (!isReady) {
            pendingUtterance = clean to Locale.US
            return
        }
        speakInternal(clean, Locale.US, flush, rate)
    }

    fun speakHindiOrFallback(hindiText: String, fallbackEnglish: String, flush: Boolean = true) {
        val cleanHindi = hindiText.trim()
        if (!isReady) {
            pendingUtterance = cleanHindi to Locale.forLanguageTag("hi-IN")
            return
        }
        val engine = tts ?: return
        val hindiLocale = Locale.forLanguageTag("hi-IN")
        val availability = engine.isLanguageAvailable(hindiLocale)
        if (availability >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = hindiLocale
            engine.setSpeechRate(0.90f)
            engine.speak(
                cleanHindi,
                if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                null,
                "sd_hi_${System.nanoTime()}",
            )
        } else {
            // Gracefully fall back to reading the transliterated prompt in English voice offline
            speakEnglish(fallbackEnglish, flush = flush, rate = 0.88f)
        }
    }

    private fun speakInternal(
        text: String,
        locale: Locale,
        flush: Boolean = true,
        rate: Float = 0.92f,
    ) {
        val engine = tts ?: return
        val availability = engine.isLanguageAvailable(locale)
        engine.language = if (availability >= TextToSpeech.LANG_AVAILABLE) locale else Locale.getDefault()
        engine.setSpeechRate(rate)
        engine.speak(
            text,
            if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
            null,
            "sd_en_${System.nanoTime()}",
        )
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
            isReady = false
        }
    }
}

@Composable
fun rememberOfflineSpeaker(): OfflineSpeaker {
    val context = LocalContext.current
    val speaker = remember(context) { OfflineSpeaker(context) }
    DisposableEffect(speaker) {
        onDispose { speaker.shutdown() }
    }
    return speaker
}
