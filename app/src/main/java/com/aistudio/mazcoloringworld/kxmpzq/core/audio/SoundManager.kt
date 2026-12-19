package com.aistudio.mazcoloringworld.kxmpzq.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight, 100% offline synthesized audio manager for gentle child-friendly
 * tap pops, success chimes, and a soft pentatonic lullaby background melody.
 * Requires no external audio assets or internet permissions.
 */
class SoundManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null

    @Volatile
    var soundEffectsEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = false
        private set

    @Volatile
    var musicVolume: Float = 0.45f

    fun playTapPop() {
        if (!soundEffectsEnabled) return
        playTone(freqHz = 580.0, durationMs = 70, gain = 0.25f)
    }

    fun playFillSplash() {
        if (!soundEffectsEnabled) return
        scope.launch {
            playToneSync(freqHz = 523.25, durationMs = 65, gain = 0.22f)
            playToneSync(freqHz = 659.25, durationMs = 80, gain = 0.20f)
        }
    }

    fun playSuccessChime() {
        if (!soundEffectsEnabled) return
        scope.launch {
            playToneSync(freqHz = 523.25, durationMs = 90, gain = 0.24f)
            playToneSync(freqHz = 659.25, durationMs = 90, gain = 0.24f)
            playToneSync(freqHz = 783.99, durationMs = 150, gain = 0.26f)
        }
    }

    fun updateMusicState(enabled: Boolean, volume: Float) {
        musicVolume = volume.coerceIn(0f, 1f)
        if (enabled == musicEnabled) return
        musicEnabled = enabled
        if (enabled) {
            startBackgroundMusic()
        } else {
            stopBackgroundMusic()
        }
    }

    private fun startBackgroundMusic() {
        musicJob?.cancel()
        musicJob = scope.launch {
            // Gentle C-major pentatonic music-box notes
            val melody = doubleArrayOf(
                523.25, 659.25, 783.99, 659.25,
                587.33, 659.25, 523.25, 392.00,
                523.25, 587.33, 659.25, 783.99,
                880.00, 783.99, 659.25, 523.25
            )
            var index = 0
            while (isActive && musicEnabled) {
                val vol = (musicVolume * 0.14f).coerceIn(0f, 0.2f)
                if (vol > 0.005f) {
                    playToneSync(melody[index % melody.size], durationMs = 420, gain = vol)
                } else {
                    kotlinx.coroutines.delay(420)
                }
                index++
            }
        }
    }

    fun stopBackgroundMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    private fun playTone(freqHz: Double, durationMs: Int, gain: Float) {
        scope.launch {
            playToneSync(freqHz, durationMs, gain)
        }
    }

    private fun playToneSync(freqHz: Double, durationMs: Int, gain: Float) {
        runCatching {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs) / 1000
            if (numSamples <= 0) return
            val buffer = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val env = exp(-5.0 * i / numSamples)
                val sample = sin(2.0 * PI * freqHz * t) * env * gain
                buffer[i] = (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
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
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(buffer.size * 2)
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 15L)
            track.stop()
            track.release()
        }
    }
}
