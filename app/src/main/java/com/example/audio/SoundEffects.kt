package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes playful board game sound effects natively via Android AudioTrack
 * with zero external audio assets or runtime permissions required.
 */
object SoundEffects {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var isMuted: Boolean = false

    fun playWheelTick() {
        if (isMuted) return
        playToneSequence(listOf(ToneStep(880.0, 26, 0.22)))
    }

    fun playPaydayChime() {
        if (isMuted) return
        playToneSequence(
            listOf(
                ToneStep(523.25, 70, 0.30), // C5
                ToneStep(659.25, 70, 0.32), // E5
                ToneStep(783.99, 130, 0.36) // G5
            )
        )
    }

    fun playMilestoneFanfare() {
        if (isMuted) return
        playToneSequence(
            listOf(
                ToneStep(523.25, 80, 0.30),
                ToneStep(659.25, 80, 0.30),
                ToneStep(783.99, 80, 0.32),
                ToneStep(1046.50, 210, 0.38)
            )
        )
    }

    fun playEventPop(positive: Boolean) {
        if (isMuted) return
        if (positive) {
            playToneSequence(
                listOf(
                    ToneStep(587.33, 65, 0.28),
                    ToneStep(880.00, 120, 0.32)
                )
            )
        } else {
            playToneSequence(
                listOf(
                    ToneStep(392.00, 80, 0.28),
                    ToneStep(293.66, 140, 0.26)
                )
            )
        }
    }

    fun playButtonClick() {
        if (isMuted) return
        playToneSequence(listOf(ToneStep(640.0, 22, 0.16)))
    }

    private data class ToneStep(val freqHz: Double, val durationMs: Int, val volume: Double)

    private fun playToneSequence(steps: List<ToneStep>) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val totalSamples = steps.sumOf { (sampleRate * it.durationMs) / 1000 }
                if (totalSamples <= 0) return@runCatching
                val pcm = ShortArray(totalSamples)
                var offset = 0
                for (step in steps) {
                    val count = (sampleRate * step.durationMs) / 1000
                    for (i in 0 until count) {
                        val t = i.toDouble() / sampleRate
                        val env = exp(-5.0 * i.toDouble() / count.coerceAtLeast(1))
                        val wave = sin(2.0 * PI * step.freqHz * t)
                        val sample = (wave * env * step.volume * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        pcm[offset + i] = sample.toShort()
                    }
                    offset += count
                }

                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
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
                    .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val totalMs = steps.sumOf { it.durationMs }.toLong() + 80L
                kotlinx.coroutines.delay(totalMs)
                track.stop()
                track.release()
            }
        }
    }
}
