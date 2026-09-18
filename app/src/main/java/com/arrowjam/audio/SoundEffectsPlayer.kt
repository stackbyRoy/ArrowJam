package com.arrowjam.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEffectsPlayer {

    private val sampleRate = 44100

    private val tapPcm by lazy { generateClickSound(durationMs = 40, frequency = 520.0) }
    private val blockedPcm by lazy { generateMutedTick(durationMs = 60, frequency = 180.0) }
    private val whooshPcm by lazy { generateWhooshSound(durationMs = 180) }
    private val victoryPcm by lazy { generateChimeSequence() }
    private val splashPcm by lazy { generateSplashChime() }

    fun playTap(enabled: Boolean) {
        if (!enabled) return
        playPcm(tapPcm)
    }

    fun playBlocked(enabled: Boolean) {
        if (!enabled) return
        playPcm(blockedPcm)
    }

    fun playEscape(enabled: Boolean) {
        if (!enabled) return
        playPcm(whooshPcm)
    }

    fun playWin(enabled: Boolean) {
        if (!enabled) return
        playPcm(victoryPcm)
    }

    fun playSplash(enabled: Boolean) {
        if (!enabled) return
        playPcm(splashPcm)
    }

    private fun playPcm(pcmData: ShortArray) {
        CoroutineScope(Dispatchers.Default).launch {
            try {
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
                    .setBufferSizeInBytes(pcmData.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcmData, 0, pcmData.size)
                track.play()
                // Release after playback finishes
                kotlinx.coroutines.delay((pcmData.size.toFloat() / sampleRate * 1000).toLong() + 50)
                track.stop()
                track.release()
            } catch (_: Exception) {}
        }
    }

    private fun generateClickSound(durationMs: Int, frequency: Double): ShortArray {
        val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val decay = exp(-t * 80.0) // sharp, clean drop-off
            val sample = sin(2.0 * PI * frequency * t) * decay * 0.4
            buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767).toShort()
        }
        return buffer
    }

    private fun generateMutedTick(durationMs: Int, frequency: Double): ShortArray {
        val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val decay = exp(-t * 60.0)
            val sample = (sin(2.0 * PI * frequency * t) + 0.3 * sin(2.0 * PI * (frequency * 1.5) * t)) * decay * 0.35
            buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767).toShort()
        }
        return buffer
    }

    private fun generateWhooshSound(durationMs: Int): ShortArray {
        val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / numSamples // 0.0 to 1.0
            // Sweeping frequency from 300Hz up to 750Hz, then settling
            val freq = 300.0 + 450.0 * t
            val envelope = sin(PI * t) // smooth arc
            val noise = (Math.random() * 2.0 - 1.0) * 0.15
            val sample = (sin(2.0 * PI * freq * (i.toDouble() / sampleRate)) * 0.85 + noise) * envelope * 0.4
            buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767).toShort()
        }
        return buffer
    }

    private fun generateChimeSequence(): ShortArray {
        // C5 (523Hz), E5 (659Hz), G5 (784Hz), C6 (1046Hz) arpeggio
        val notes = listOf(523.25, 659.25, 783.99, 1046.50)
        val noteDuration = 0.14 // seconds per note
        val tailDuration = 0.35 // tail on last note
        val totalSeconds = noteDuration * 3 + tailDuration
        val numSamples = (sampleRate * totalSeconds).toInt()
        val buffer = ShortArray(numSamples)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0

            for ((idx, freq) in notes.withIndex()) {
                val noteStart = idx * noteDuration
                if (t >= noteStart) {
                    val noteT = t - noteStart
                    val decay = exp(-noteT * 6.5)
                    sample += sin(2.0 * PI * freq * noteT) * decay * 0.25
                }
            }
            buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767).toShort()
        }
        return buffer
    }

    private fun generateSplashChime(): ShortArray {
        // Grand intro chord & arpeggio: C5 (523.25), F5 (698.46), G5 (783.99), C6 (1046.50), E6 (1318.51)
        val notes = listOf(523.25, 698.46, 783.99, 1046.50, 1318.51)
        val noteDuration = 0.12 // seconds per note
        val tailDuration = 0.65 // rich reverb tail
        val totalSeconds = noteDuration * 4 + tailDuration
        val numSamples = (sampleRate * totalSeconds).toInt()
        val buffer = ShortArray(numSamples)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0

            // Ambient aerodynamic swoosh in first 0.35s
            if (t < 0.35) {
                val swooshT = t / 0.35
                val swooshFreq = 220.0 + 380.0 * swooshT
                val swooshEnv = sin(PI * swooshT) * 0.12
                sample += sin(2.0 * PI * swooshFreq * t) * swooshEnv
            }

            // Crystal chimes
            for ((idx, freq) in notes.withIndex()) {
                val noteStart = idx * noteDuration
                if (t >= noteStart) {
                    val noteT = t - noteStart
                    val decay = exp(-noteT * 4.2)
                    // Fundamental + subtle harmonic overtone for crystal sparkle
                    val noteSample = sin(2.0 * PI * freq * noteT) + 0.3 * sin(4.0 * PI * freq * noteT)
                    sample += noteSample * decay * 0.22
                }
            }
            buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767).toShort()
        }
        return buffer
    }
}
