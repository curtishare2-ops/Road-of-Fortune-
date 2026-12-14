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
 * Cheerful looping procedural board-game background music track synthesized cleanly via Android AudioTrack.
 * Plays an upbeat C-major / F-major / G-major marimba melody, warm bassline, and light percussion.
 */
object BackgroundMusic {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var isMuted: Boolean = false
        private set

    @Volatile
    var volume: Float = 0.55f
        private set

    @Volatile
    private var hasStartedByInteraction = false

    @Volatile
    private var isPausedForLifecycle = false

    private var loopTrack: AudioTrack? = null
    private val trackLock = Any()

    fun ensureStartedOnFirstInteraction() {
        if (hasStartedByInteraction) return
        hasStartedByInteraction = true
        if (!isMuted && !isPausedForLifecycle) {
            startOrResumeTrack()
        }
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
        synchronized(trackLock) {
            val t = loopTrack
            if (muted) {
                runCatching { t?.pause() }
            } else if (hasStartedByInteraction && !isPausedForLifecycle) {
                if (t == null) startOrResumeTrack() else runCatching {
                    t.setVolume(volume)
                    t.play()
                }
            }
        }
    }

    fun setVolume(newVolume: Float) {
        volume = newVolume.coerceIn(0f, 1f)
        synchronized(trackLock) {
            runCatching {
                loopTrack?.setVolume(if (isMuted) 0f else volume)
            }
        }
    }

    fun onAppForeground() {
        isPausedForLifecycle = false
        if (hasStartedByInteraction && !isMuted) {
            startOrResumeTrack()
        }
    }

    fun onAppBackground() {
        isPausedForLifecycle = true
        synchronized(trackLock) {
            runCatching { loopTrack?.pause() }
        }
    }

    private fun startOrResumeTrack() {
        scope.launch {
            synchronized(trackLock) {
                val existing = loopTrack
                if (existing != null) {
                    runCatching {
                        existing.setVolume(volume)
                        existing.play()
                    }
                    return@launch
                }

                runCatching {
                    val sampleRate = 22050
                    val pcm = synthesizeCheerfulLoop(sampleRate)
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
                        .setBufferSizeInBytes(pcm.size * 2)
                        .build()

                    track.write(pcm, 0, pcm.size)
                    track.setLoopPoints(0, pcm.size, -1)
                    track.setVolume(volume)
                    if (!isMuted && !isPausedForLifecycle) {
                        track.play()
                    }
                    loopTrack = track
                }
            }
        }
    }

    private fun synthesizeCheerfulLoop(sampleRate: Int): ShortArray {
        // 32 sixteenth-note steps (4 bars at 120 BPM = 8.0 seconds seamless loop)
        val steps = 32
        val stepSec = 0.25 // 8th notes at 120 BPM (4 bars * 8 eighth notes = 32 steps)
        val totalSamples = (steps * stepSec * sampleRate).toInt()
        val mix = DoubleArray(totalSamples)

        // Bright marimba / plucked synth melody (frequencies in Hz, 0.0 = rest)
        val c5 = 523.25
        val d5 = 587.33
        val e5 = 659.25
        val f5 = 698.46
        val g5 = 783.99
        val a5 = 880.00
        val c6 = 1046.50

        val melody = doubleArrayOf(
            // Bar 1 (C major)
            e5, g5, c6, g5, e5, 0.0, g5, e5,
            // Bar 2 (F major)
            f5, a5, c6, a5, f5, 0.0, a5, f5,
            // Bar 3 (G major)
            d5, g5, a5, g5, d5, g5, e5, d5,
            // Bar 4 (C major turnaround)
            c5, e5, g5, c6, g5, e5, c5, 0.0
        )

        // Warm bassline (C3 / F3 / G3)
        val c3 = 130.81
        val f3 = 174.61
        val g3 = 196.00
        val bass = doubleArrayOf(
            c3, 0.0, g3, 0.0, c3, 0.0, g3, 0.0,
            f3, 0.0, c3, 0.0, f3, 0.0, c3, 0.0,
            g3, 0.0, d5 * 0.25, 0.0, g3, 0.0, d5 * 0.25, 0.0,
            c3, 0.0, g3, 0.0, c3, 0.0, 0.0, 0.0
        )

        val rng = Random(777)

        for (step in 0 until steps) {
            val startIdx = (step * stepSec * sampleRate).toInt()
            val noteSamples = (stepSec * sampleRate).toInt()
            val melFreq = melody[step]
            val bassFreq = bass[step]
            val isKick = step % 4 == 0
            val isHat = step % 2 == 1

            for (i in 0 until noteSamples * 2) {
                val idx = startIdx + i
                if (idx >= totalSamples) break
                val t = i.toDouble() / sampleRate

                var sampleVal = 0.0

                // 1. Marimba / plucked synth melody (smooth sine + gentle 2nd harmonic)
                if (melFreq > 0.0 && i < (noteSamples * 1.4).toInt()) {
                    val env = exp(-8.5 * t) * (1.0 - exp(-90.0 * t))
                    val osc = sin(2.0 * PI * melFreq * t) + 0.22 * sin(4.0 * PI * melFreq * t)
                    sampleVal += osc * env * 0.24
                }

                // 2. Warm Bassline
                if (bassFreq > 0.0 && i < (noteSamples * 1.6).toInt()) {
                    val env = exp(-5.0 * t) * (1.0 - exp(-70.0 * t))
                    val osc = sin(2.0 * PI * bassFreq * t) + 0.14 * sin(4.0 * PI * bassFreq * t)
                    sampleVal += osc * env * 0.26
                }

                // 3. Soft Percussion (Kick on beat, light hi-hat on offbeat)
                if (isKick && i < (sampleRate * 0.09).toInt()) {
                    val kEnv = exp(-28.0 * t)
                    val kFreq = 120.0 * exp(-18.0 * t) + 46.0
                    sampleVal += sin(2.0 * PI * kFreq * t) * kEnv * 0.22
                }
                if (isHat && i < (sampleRate * 0.04).toInt()) {
                    val hEnv = exp(-70.0 * t)
                    sampleVal += rng.nextDouble(-1.0, 1.0) * hEnv * 0.07
                }

                mix[idx] += sampleVal
            }
        }

        // Convert to 16-bit PCM with gentle soft limiting & seamless loop boundary
        val pcm = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val clamped = mix[i].coerceIn(-0.92, 0.92)
            pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }
}
