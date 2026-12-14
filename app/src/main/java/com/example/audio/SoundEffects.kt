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
import kotlin.random.Random

/**
 * Synthesizes playful board game sound effects natively via Android AudioTrack
 * (wheel ticks, car engine hum, card flip whoosh, coin chimes, fanfares, and alert buzzers).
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
                ToneStep(523.25, 65, 0.28), // C5
                ToneStep(659.25, 65, 0.30), // E5
                ToneStep(783.99, 75, 0.32), // G5
                ToneStep(1046.50, 150, 0.36) // C6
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
                ToneStep(1046.50, 220, 0.38)
            )
        )
    }

    fun playEventPop(positive: Boolean) {
        if (isMuted) return
        if (positive) {
            playToneSequence(
                listOf(
                    ToneStep(587.33, 65, 0.28),
                    ToneStep(880.00, 125, 0.32)
                )
            )
        } else {
            playAlertBuzzer()
        }
    }

    fun playAlertBuzzer() {
        if (isMuted) return
        playToneSequence(
            listOf(
                ToneStep(349.23, 95, 0.26), // F4
                ToneStep(261.63, 180, 0.28) // C4
            )
        )
    }

    fun playButtonClick() {
        if (isMuted) return
        playToneSequence(listOf(ToneStep(640.0, 22, 0.16)))
    }

    fun playCardFlipWhoosh() {
        if (isMuted) return
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val durationMs = 240
                val totalSamples = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(totalSamples)
                val rng = Random(42)
                var prevNoise = 0.0
                for (i in 0 until totalSamples) {
                    val p = i.toDouble() / totalSamples
                    // Filtered noise swell + crisp tonal snap at the flip midpoint
                    val env = sin(PI * p)
                    val white = rng.nextDouble(-1.0, 1.0)
                    val lp = prevNoise * 0.65 + white * 0.35
                    prevNoise = lp
                    val snap = if (p > 0.55) {
                        val sp = (p - 0.55) / 0.45
                        sin(2.0 * PI * 740.0 * i / sampleRate) * exp(-8.0 * sp) * 0.35
                    } else 0.0
                    val sample = ((lp * env * 0.28 + snap) * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    pcm[i] = sample.toShort()
                }
                playPcmBuffer(sampleRate, pcm, durationMs + 60L)
            }
        }
    }

    fun playEngineHum(durationMs: Int = 460) {
        if (isMuted) return
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val totalSamples = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(totalSamples)
                var phase = 0.0
                for (i in 0 until totalSamples) {
                    val p = i.toDouble() / totalSamples
                    val freq = 82.0 + 48.0 * sin(PI * p)
                    phase += 2.0 * PI * freq / sampleRate
                    val env = sin(PI * p).coerceAtLeast(0.0)
                    val wave = sin(phase) * 0.65 + sin(phase * 2.0) * 0.25 + sin(phase * 3.0) * 0.10
                    val sample = (wave * env * 0.22 * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    pcm[i] = sample.toShort()
                }
                playPcmBuffer(sampleRate, pcm, durationMs + 50L)
            }
        }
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
                        val wave = sin(2.0 * PI * step.freqHz * t) + 0.18 * sin(4.0 * PI * step.freqHz * t)
                        val sample = (wave * env * step.volume * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        pcm[offset + i] = sample.toShort()
                    }
                    offset += count
                }
                val totalMs = steps.sumOf { it.durationMs }.toLong() + 80L
                playPcmBuffer(sampleRate, pcm, totalMs)
            }
        }
    }

    private suspend fun playPcmBuffer(sampleRate: Int, pcm: ShortArray, waitMs: Long) {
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
        kotlinx.coroutines.delay(waitMs)
        track.stop()
        track.release()
    }
}
