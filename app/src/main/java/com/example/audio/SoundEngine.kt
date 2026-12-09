package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import com.example.model.SoundPackId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEngine(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var lastCollisionMs = 0L

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        tts?.language = Locale.US
                        ttsReady = true
                    } catch (_: Exception) {}
                }
            }
        } catch (_: Exception) {}
    }

    fun playPackMove(kind: String, pack: SoundPackId, muted: Boolean) {
        if (muted) return
        when (pack) {
            SoundPackId.CHIMES -> {
                val f = when (kind) {
                    "rotate" -> 523.25
                    "slide" -> 392.0
                    "drop" -> 293.66
                    "echo" -> 659.25
                    "anchor" -> 440.0
                    else -> 480.0
                }
                playTone(f, 0.14, 0, 0.18, f * 1.12)
            }
            SoundPackId.SYNTH -> {
                val f = when (kind) {
                    "rotate" -> 330.0
                    "slide" -> 220.0
                    "drop" -> 185.0
                    "echo" -> 554.37
                    "anchor" -> 277.18
                    else -> 300.0
                }
                playTone(f, 0.12, 1, 0.16, f * 1.25)
            }
            SoundPackId.CLICK -> {
                val f = if (kind == "drop") 160.0 else 720.0
                playTone(f, 0.045, 2, 0.10, 180.0)
            }
        }
    }

    fun playCollision(impulse: Float, muted: Boolean) {
        if (muted) return
        val now = System.currentTimeMillis()
        if (now - lastCollisionMs < 55L) return
        lastCollisionMs = now
        val vol = (impulse * 0.12).coerceIn(0.05, 0.25)
        val freq = (90.0 + impulse * 35.0).coerceIn(85.0, 320.0)
        playTone(freq, 0.09, 1, vol, 55.0)
    }

    fun playWin(muted: Boolean) {
        if (muted) return
        val notes = listOf(523.25, 659.25, 783.99, 1046.50)
        scope.launch {
            for (n in notes) {
                playToneSync(n, 0.22, 0, 0.20, n)
                kotlinx.coroutines.delay(75)
            }
        }
    }

    fun speak(text: String, enabled: Boolean) {
        if (!enabled || !ttsReady) return
        try {
            tts?.setSpeechRate(1.05f)
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "cp_${System.currentTimeMillis()}")
        } catch (_: Exception) {}
    }

    private fun playTone(freq: Double, durSec: Double, waveType: Int, vol: Double, slideTo: Double) {
        scope.launch {
            playToneSync(freq, durSec, waveType, vol, slideTo)
        }
    }

    private fun playToneSync(freq: Double, durSec: Double, waveType: Int, vol: Double, slideTo: Double) {
        try {
            val sampleRate = 22050
            val count = (sampleRate * durSec).toInt().coerceAtLeast(256)
            val samples = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / count
                val curFreq = freq + (slideTo - freq) * t
                phase += (2.0 * PI * curFreq) / sampleRate
                val raw = when (waveType) {
                    1 -> { // triangle
                        val norm = (phase / (2.0 * PI)) % 1.0
                        1.0 - 4.0 * kotlin.math.abs(norm - 0.5)
                    }
                    2 -> if (sin(phase) >= 0.0) 0.7 else -0.7 // soft square
                    else -> sin(phase)
                }
                val env = (i / (sampleRate * 0.01)).coerceAtMost(1.0) * exp(-4.5 * t)
                samples[i] = (raw * env * vol * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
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
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((durSec * 1000).toLong() + 30L)
            track.stop()
            track.release()
        } catch (_: Exception) {}
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
    }
}
