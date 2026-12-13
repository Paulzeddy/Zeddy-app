package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight, 100% offline procedural retro-arcade sound synthesizer.
 * Uses zero bundled audio files and requires zero Android permissions.
 */
object ArcadeSoundEngine {

    private const val SAMPLE_RATE = 22050
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "arcade-synth").apply { isDaemon = true }
    }

    @Volatile
    var enabled: Boolean = true

    val musicEnabled: Boolean
        get() = ArcadeMusicPlaylist.isEnabled

    fun setMusicEnabled(turnOn: Boolean) {
        ArcadeMusicPlaylist.setEnabled(turnOn)
    }

    fun playRefereeFoulWhistle() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 2860.0, durationMs = 135, volume = 0.30f, wave = WaveType.WHISTLE),
                ToneNote(freqHz = 0.0, durationMs = 45, volume = 0f, wave = WaveType.SINE),
                ToneNote(freqHz = 2940.0, durationMs = 240, volume = 0.32f, wave = WaveType.WHISTLE)
            )
        )
    }

    fun playTap() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 680.0, durationMs = 26, volume = 0.22f, wave = WaveType.TRIANGLE)
            )
        )
    }

    fun playScore() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 587.3, durationMs = 42, volume = 0.26f, wave = WaveType.SINE),
                ToneNote(freqHz = 880.0, durationMs = 60, volume = 0.28f, wave = WaveType.SINE)
            )
        )
    }

    fun playNewBest() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 659.3, durationMs = 55, volume = 0.30f, wave = WaveType.TRIANGLE),
                ToneNote(freqHz = 880.0, durationMs = 55, volume = 0.30f, wave = WaveType.TRIANGLE),
                ToneNote(freqHz = 1318.5, durationMs = 110, volume = 0.34f, wave = WaveType.SINE)
            )
        )
    }

    fun playStageUp() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 440.0, durationMs = 50, volume = 0.28f, wave = WaveType.TRIANGLE),
                ToneNote(freqHz = 659.3, durationMs = 50, volume = 0.30f, wave = WaveType.TRIANGLE),
                ToneNote(freqHz = 987.8, durationMs = 95, volume = 0.32f, wave = WaveType.SINE)
            )
        )
    }

    fun playVictory() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 523.3, durationMs = 70, volume = 0.30f, wave = WaveType.TRIANGLE),
                ToneNote(freqHz = 659.3, durationMs = 70, volume = 0.30f, wave = WaveType.TRIANGLE),
                ToneNote(freqHz = 784.0, durationMs = 75, volume = 0.32f, wave = WaveType.TRIANGLE),
                ToneNote(freqHz = 1046.5, durationMs = 170, volume = 0.36f, wave = WaveType.SINE)
            )
        )
    }

    fun playGameOver() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 392.0, durationMs = 90, volume = 0.28f, wave = WaveType.SQUARE_SOFT),
                ToneNote(freqHz = 311.1, durationMs = 100, volume = 0.26f, wave = WaveType.SQUARE_SOFT),
                ToneNote(freqHz = 233.1, durationMs = 180, volume = 0.24f, wave = WaveType.TRIANGLE)
            )
        )
    }

    fun playGoalCelebration() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 440.0, durationMs = 70, volume = 0.34f, wave = WaveType.SQUARE_SOFT),
                ToneNote(freqHz = 554.4, durationMs = 70, volume = 0.35f, wave = WaveType.SQUARE_SOFT),
                ToneNote(freqHz = 659.3, durationMs = 90, volume = 0.36f, wave = WaveType.TRIANGLE),
                ToneNote(freqHz = 880.0, durationMs = 210, volume = 0.38f, wave = WaveType.SINE)
            )
        )
    }

    fun playTrophyLift() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 523.3, durationMs = 85, volume = 0.34f, wave = WaveType.TRIANGLE),
                ToneNote(freqHz = 659.3, durationMs = 85, volume = 0.35f, wave = WaveType.TRIANGLE),
                ToneNote(freqHz = 784.0, durationMs = 85, volume = 0.36f, wave = WaveType.TRIANGLE),
                ToneNote(freqHz = 1046.5, durationMs = 130, volume = 0.38f, wave = WaveType.SINE),
                ToneNote(freqHz = 784.0, durationMs = 85, volume = 0.34f, wave = WaveType.TRIANGLE),
                ToneNote(freqHz = 1046.5, durationMs = 260, volume = 0.40f, wave = WaveType.SINE)
            )
        )
    }

    fun playKickPass() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 175.0, durationMs = 34, volume = 0.36f, wave = WaveType.SINE),
                ToneNote(freqHz = 115.0, durationMs = 28, volume = 0.24f, wave = WaveType.TRIANGLE)
            )
        )
    }

    fun playPowerShot() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 140.0, durationMs = 42, volume = 0.44f, wave = WaveType.SQUARE_SOFT),
                ToneNote(freqHz = 240.0, durationMs = 36, volume = 0.32f, wave = WaveType.NOISE_BURST),
                ToneNote(freqHz = 95.0, durationMs = 48, volume = 0.30f, wave = WaveType.SINE)
            )
        )
    }

    fun playSlideTackle() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 320.0, durationMs = 55, volume = 0.26f, wave = WaveType.NOISE_BURST),
                ToneNote(freqHz = 180.0, durationMs = 35, volume = 0.28f, wave = WaveType.TRIANGLE)
            )
        )
    }

    fun playWhistleKickoff() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 2780.0, durationMs = 220, volume = 0.28f, wave = WaveType.WHISTLE)
            )
        )
    }

    fun playWhistleFullTime() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 2760.0, durationMs = 110, volume = 0.28f, wave = WaveType.WHISTLE),
                ToneNote(freqHz = 0.0, durationMs = 65, volume = 0f, wave = WaveType.SINE),
                ToneNote(freqHz = 2760.0, durationMs = 110, volume = 0.28f, wave = WaveType.WHISTLE),
                ToneNote(freqHz = 0.0, durationMs = 70, volume = 0f, wave = WaveType.SINE),
                ToneNote(freqHz = 2820.0, durationMs = 340, volume = 0.30f, wave = WaveType.WHISTLE)
            )
        )
    }

    fun playCrowdOoh() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 290.0, durationMs = 110, volume = 0.22f, wave = WaveType.NOISE_BURST),
                ToneNote(freqHz = 220.0, durationMs = 140, volume = 0.18f, wave = WaveType.NOISE_BURST)
            )
        )
    }

    fun playCashRegister() {
        if (!enabled) return
        playSequence(
            listOf(
                ToneNote(freqHz = 987.8, durationMs = 55, volume = 0.30f, wave = WaveType.TRIANGLE),
                ToneNote(freqHz = 1318.5, durationMs = 80, volume = 0.34f, wave = WaveType.SINE),
                ToneNote(freqHz = 1568.0, durationMs = 140, volume = 0.34f, wave = WaveType.SINE)
            )
        )
    }

    private enum class WaveType { SINE, TRIANGLE, SQUARE_SOFT, WHISTLE, NOISE_BURST }

    private data class ToneNote(
        val freqHz: Double,
        val durationMs: Int,
        val volume: Float,
        val wave: WaveType
    )

    private fun playSequence(notes: List<ToneNote>) {
        runCatching {
            executor.execute {
                runCatching {
                    val totalSamples = notes.sumOf { (SAMPLE_RATE * it.durationMs) / 1000 }
                    if (totalSamples <= 0) return@runCatching
                    val pcm = ShortArray(totalSamples)
                    var cursor = 0
                    var noiseSeed = 1337
                    for (note in notes) {
                        val count = (SAMPLE_RATE * note.durationMs) / 1000
                        val fadeSamples = (count / 6).coerceAtLeast(1)
                        for (i in 0 until count) {
                            val phase = (2.0 * PI * note.freqHz * i) / SAMPLE_RATE
                            val raw = when (note.wave) {
                                WaveType.SINE -> if (note.freqHz <= 0.0) 0.0 else sin(phase)
                                WaveType.TRIANGLE -> {
                                    val cycle = ((note.freqHz * i) / SAMPLE_RATE) % 1.0
                                    if (cycle < 0.5) (4.0 * cycle - 1.0) else (3.0 - 4.0 * cycle)
                                }
                                WaveType.SQUARE_SOFT -> {
                                    (sin(phase) + sin(3.0 * phase) / 3.0) * 0.85
                                }
                                WaveType.WHISTLE -> {
                                    // Authentic referee pea-whistle using 34 Hz flutter modulation
                                    val trill = 0.72 + 0.28 * sin((2.0 * PI * 34.0 * i) / SAMPLE_RATE)
                                    val vibrato = sin(phase + 0.35 * sin((2.0 * PI * 28.0 * i) / SAMPLE_RATE))
                                    vibrato * trill
                                }
                                WaveType.NOISE_BURST -> {
                                    noiseSeed = (noiseSeed * 1103515245 + 12345) and 0x7fffffff
                                    val white = (noiseSeed.toDouble() / 0x3fffffff.toDouble()) - 1.0
                                    white * 0.65 + sin(phase) * 0.35
                                }
                            }
                            val env = when {
                                i < fadeSamples -> i.toFloat() / fadeSamples
                                i > count - fadeSamples -> (count - i).toFloat() / fadeSamples
                                else -> 1f
                            }.coerceIn(0f, 1f)
                            val sample = (raw * env * note.volume * Short.MAX_VALUE).toInt()
                                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            if (cursor < pcm.size) {
                                pcm[cursor++] = sample.toShort()
                            }
                        }
                    }

                    val byteSize = pcm.size * 2
                    val minBuf = AudioTrack.getMinBufferSize(
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ).coerceAtLeast(byteSize)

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
                                .setSampleRate(SAMPLE_RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .setBufferSizeInBytes(maxOf(minBuf, byteSize))
                        .build()

                    try {
                        track.write(pcm, 0, pcm.size)
                        track.play()
                        val sleepMs = notes.sumOf { it.durationMs }.toLong() + 45L
                        Thread.sleep(sleepMs)
                    } finally {
                        runCatching { track.stop() }
                        runCatching { track.release() }
                    }
                }
            }
        }
    }
}
