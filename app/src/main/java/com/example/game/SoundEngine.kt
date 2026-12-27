package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

class SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var musicJob: Job? = null

    @Volatile
    var sfxEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = false
        private set

    private val melody = doubleArrayOf(523.25, 659.25, 783.99, 659.25, 880.0, 783.99, 659.25, 587.33)
    private var melodyIdx = 0

    fun playClick() = playTone(520.0, 0.05, Wave.TRIANGLE, 0.08, 80.0)
    fun playBubble() = playTone(380.0, 0.09, Wave.SINE, 0.09, 320.0)
    fun playPet() {
        playTone(523.0, 0.09, Wave.SINE, 0.09, 90.0)
        playTone(659.0, 0.11, Wave.TRIANGLE, 0.08, 60.0, 50L)
    }
    fun playEat() {
        playTone(420.0, 0.06, Wave.TRIANGLE, 0.1, 140.0)
        playTone(580.0, 0.08, Wave.TRIANGLE, 0.1, 180.0, 70L)
    }
    fun playCoin() {
        playTone(784.0, 0.07, Wave.SQUARE, 0.05)
        playTone(1046.0, 0.14, Wave.SQUARE, 0.05, 0.0, 70L)
    }
    fun playSad() {
        playTone(310.0, 0.14, Wave.SAW, 0.05, -70.0)
        playTone(230.0, 0.22, Wave.SAW, 0.05, -60.0, 130L)
    }
    fun playSpin() = playTone(460.0, 0.12, Wave.SINE, 0.08, 220.0)
    fun playHatch() {
        listOf(523.0, 659.0, 784.0, 1046.0, 1318.0).forEachIndexed { i, f ->
            playTone(f, 0.14, Wave.TRIANGLE, 0.1, 20.0, i * 70L)
        }
    }

    fun toggleMusic(): Boolean {
        musicEnabled = !musicEnabled
        if (musicEnabled) {
            musicJob?.cancel()
            musicJob = scope.launch {
                while (isActive && musicEnabled) {
                    val freq = melody[melodyIdx % melody.size]
                    melodyIdx++
                    playRawTone(freq, 0.45, Wave.SINE, 0.04, 0.0)
                    delay(520L)
                }
            }
        } else {
            musicJob?.cancel()
            musicJob = null
        }
        return musicEnabled
    }

    fun release() {
        musicEnabled = false
        musicJob?.cancel()
        scope.cancel()
    }

    private enum class Wave { SINE, TRIANGLE, SQUARE, SAW }

    private fun playTone(
        freq: Double,
        durationSec: Double,
        wave: Wave,
        volume: Double,
        slide: Double = 0.0,
        delayMs: Long = 0L,
    ) {
        if (!sfxEnabled) return
        scope.launch {
            if (delayMs > 0L) delay(delayMs)
            playRawTone(freq, durationSec, wave, volume, slide)
        }
    }

    private fun playRawTone(
        startFreq: Double,
        durationSec: Double,
        wave: Wave,
        volume: Double,
        slide: Double,
    ) {
        try {
            val sampleRate = 22050
            val count = max(1, (sampleRate * durationSec).toInt())
            val samples = ShortArray(count)
            var phase = 0.0
            val endFreq = max(40.0, startFreq + slide)
            for (i in 0 until count) {
                val t = i.toDouble() / count
                val freq = if (slide == 0.0) startFreq else startFreq * (endFreq / startFreq).pow(t)
                phase += 2.0 * PI * freq / sampleRate
                val raw = when (wave) {
                    Wave.SINE -> sin(phase)
                    Wave.TRIANGLE -> {
                        val p = (phase / (2.0 * PI)) % 1.0
                        if (p < 0.5) 4.0 * p - 1.0 else 3.0 - 4.0 * p
                    }
                    Wave.SQUARE -> if (sin(phase) >= 0.0) 1.0 else -1.0
                    Wave.SAW -> 2.0 * ((phase / (2.0 * PI)) % 1.0) - 1.0
                }
                val env = if (t < 0.08) t / 0.08 else exp(-4.0 * (t - 0.08))
                samples[i] = (raw * volume * env * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(count * 2)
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
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, count)
            track.play()
            Thread.sleep((durationSec * 1000).toLong() + 40L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // AudioTrack may be unavailable in test environments
        }
    }
}
