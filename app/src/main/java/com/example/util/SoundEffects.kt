package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * 100% offline synthesized game sound effects engine using Android AudioTrack.
 * Generates crisp, zero-latency tones without requiring internet or bundled MP3 files.
 */
class SoundEffects {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    /** Crisp bright ascending chime played on a correct sentence. */
    fun playCorrect() {
        val pcm = concat(
            tone(523.25, 0.09, 0.42), // C5
            tone(659.25, 0.09, 0.45), // E5
            tone(783.99, 0.11, 0.48), // G5
            tone(1046.50, 0.24, 0.52), // C6
        )
        playPcm(pcm)
    }

    /** Classic low double-buzz game sound effect played on a wrong attempt. */
    fun playWrong() {
        val pcm = concat(
            buzz(210.0, 0.13, 0.48),
            silence(0.045),
            buzz(155.0, 0.22, 0.52),
        )
        playPcm(pcm)
    }

    /** Triumphant rising fanfare played on Level Up or Rank Up. */
    fun playRankUp() {
        val pcm = concat(
            tone(523.25, 0.09, 0.44),  // C5
            tone(659.25, 0.09, 0.46),  // E5
            tone(783.99, 0.09, 0.48),  // G5
            tone(987.77, 0.10, 0.50),  // B5
            tone(1046.50, 0.12, 0.54), // C6
            tone(1318.51, 0.30, 0.56), // E6
        )
        playPcm(pcm)
    }

    /** Subtle soft pop when tapping a word tile. */
    fun playTap() {
        playPcm(tone(660.0, 0.032, 0.18))
    }

    fun release() {
        scope.cancel()
    }

    private fun playPcm(samples: ShortArray) {
        scope.launch {
            runCatching {
                val bufferBytes = samples.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(bufferBytes)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                val durationMs = (samples.size * 1000L / sampleRate) + 120L
                kotlinx.coroutines.delay(durationMs)
                track.stop()
                track.release()
            }
        }
    }

    private fun tone(freqHz: Double, durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val data = ShortArray(count)
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val attack = (i / (sampleRate * 0.006)).coerceIn(0.0, 1.0)
            val decay = (1.0 - progress).let { it * it }
            val env = attack * (0.25 + 0.75 * decay)
            val fundamental = sin(2.0 * PI * freqHz * i / sampleRate)
            val overtone = 0.22 * sin(4.0 * PI * freqHz * i / sampleRate)
            val sample = (fundamental + overtone) * env * volume
            data[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return data
    }

    private fun buzz(freqHz: Double, durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val data = ShortArray(count)
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val attack = (i / (sampleRate * 0.005)).coerceIn(0.0, 1.0)
            val release = ((1.0 - progress) * 4.0).coerceIn(0.0, 1.0)
            val env = attack * release
            val slideFreq = freqHz * (1.0 - 0.14 * progress)
            val phase = 2.0 * PI * slideFreq * i / sampleRate
            // Blended harmonics give a punchy unmistakable buzzer sound without harsh clipping.
            val wave = 0.65 * sin(phase) + 0.30 * sin(2.0 * phase) + 0.20 * sin(3.0 * phase)
            val sample = wave * env * volume
            data[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return data
    }

    private fun silence(durationSec: Double): ShortArray =
        ShortArray((sampleRate * durationSec).toInt().coerceAtLeast(1))

    private fun concat(vararg parts: ShortArray): ShortArray {
        val total = parts.sumOf { it.size }
        val result = ShortArray(total)
        var offset = 0
        for (part in parts) {
            part.copyInto(result, destinationOffset = offset)
            offset += part.size
        }
        return result
    }
}

@Composable
fun rememberSoundEffects(): SoundEffects {
    val sfx = remember { SoundEffects() }
    DisposableEffect(Unit) {
        onDispose { sfx.release() }
    }
    return sfx
}
