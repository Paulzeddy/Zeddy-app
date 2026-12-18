package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.sin

data class BuiltInTrack(
    val id: Int,
    val title: String,
    val mood: Int, // 1=Arcade, 2=Stadium, 3=Chill
    val noteDurationMs: Int,
    val melody: DoubleArray,
    val bass: DoubleArray,
    val hasBeat: Boolean
)

data class FreeOnlineStation(
    val title: String,
    val url: String,
    val mood: Int
)

/**
 * Dynamic auto-switching music DJ engine:
 * - Cycles automatically between 6 rich polyphonic offline tracks every ~28 seconds.
 * - Adapts mood automatically in Auto-DJ mode when switching between Soccer, Puzzle, or Arcade.
 * - Optionally streams free non-commercial online music stations when enabled & online,
 *   with instant seamless fallback to offline tracks whenever offline or unavailable.
 */
object ArcadeMusicPlaylist {

    private const val SAMPLE_RATE = 22050

    val playlistModeLabels: List<Pair<Int, String>> = listOf(
        0 to "Auto-DJ",
        1 to "Arcade",
        2 to "Stadium",
        3 to "Chill"
    )

    val builtInTracks: List<BuiltInTrack> = listOf(
        BuiltInTrack(
            id = 0,
            title = "Neon Arcade Drive",
            mood = 1,
            noteDurationMs = 190,
            melody = doubleArrayOf(
                329.6, 392.0, 523.3, 659.3, 523.3, 392.0, 440.0, 523.3,
                349.2, 440.0, 587.3, 698.5, 587.3, 440.0, 493.9, 587.3,
                392.0, 493.9, 587.3, 784.0, 659.3, 587.3, 523.3, 493.9,
                329.6, 392.0, 493.9, 659.3, 587.3, 523.3, 440.0, 392.0
            ),
            bass = doubleArrayOf(
                130.8, 130.8, 130.8, 130.8, 164.8, 164.8, 196.0, 196.0,
                146.8, 146.8, 146.8, 146.8, 174.6, 174.6, 196.0, 196.0,
                196.0, 196.0, 196.0, 196.0, 164.8, 164.8, 146.8, 146.8,
                110.0, 110.0, 130.8, 130.8, 146.8, 146.8, 164.8, 164.8
            ),
            hasBeat = true
        ),
        BuiltInTrack(
            id = 1,
            title = "Stadium Anthem",
            mood = 2,
            noteDurationMs = 210,
            melody = doubleArrayOf(
                392.0, 392.0, 493.9, 587.3, 587.3, 523.3, 493.9, 440.0,
                392.0, 440.0, 493.9, 587.3, 659.3, 659.3, 587.3, 493.9,
                523.3, 523.3, 587.3, 659.3, 784.0, 659.3, 587.3, 523.3,
                440.0, 493.9, 587.3, 659.3, 587.3, 493.9, 440.0, 392.0
            ),
            bass = doubleArrayOf(
                196.0, 196.0, 196.0, 196.0, 146.8, 146.8, 146.8, 146.8,
                164.8, 164.8, 164.8, 164.8, 130.8, 130.8, 130.8, 130.8,
                130.8, 130.8, 146.8, 146.8, 164.8, 164.8, 196.0, 196.0,
                146.8, 146.8, 146.8, 146.8, 196.0, 196.0, 196.0, 196.0
            ),
            hasBeat = true
        ),
        BuiltInTrack(
            id = 2,
            title = "Midnight Lo-Fi",
            mood = 3,
            noteDurationMs = 310,
            melody = doubleArrayOf(
                261.6, 329.6, 392.0, 493.9, 440.0, 392.0, 329.6, 293.7,
                220.0, 261.6, 329.6, 392.0, 349.2, 329.6, 293.7, 261.6,
                293.7, 349.2, 440.0, 523.3, 493.9, 440.0, 392.0, 349.2,
                246.9, 293.7, 392.0, 440.0, 392.0, 329.6, 293.7, 261.6
            ),
            bass = doubleArrayOf(
                130.8, 130.8, 130.8, 130.8, 130.8, 130.8, 123.5, 123.5,
                110.0, 110.0, 110.0, 110.0, 110.0, 110.0, 98.0, 98.0,
                146.8, 146.8, 146.8, 146.8, 146.8, 146.8, 130.8, 130.8,
                98.0, 98.0, 98.0, 98.0, 123.5, 123.5, 130.8, 130.8
            ),
            hasBeat = false
        ),
        BuiltInTrack(
            id = 3,
            title = "Championship Glory",
            mood = 2,
            noteDurationMs = 195,
            melody = doubleArrayOf(
                523.3, 587.3, 659.3, 784.0, 659.3, 784.0, 880.0, 784.0,
                698.5, 659.3, 587.3, 659.3, 523.3, 440.0, 493.9, 523.3,
                587.3, 659.3, 784.0, 880.0, 784.0, 659.3, 587.3, 659.3,
                523.3, 587.3, 659.3, 587.3, 523.3, 493.9, 440.0, 523.3
            ),
            bass = doubleArrayOf(
                130.8, 130.8, 164.8, 164.8, 196.0, 196.0, 174.6, 174.6,
                146.8, 146.8, 196.0, 196.0, 130.8, 130.8, 110.0, 110.0,
                146.8, 146.8, 164.8, 164.8, 196.0, 196.0, 174.6, 174.6,
                130.8, 130.8, 196.0, 196.0, 130.8, 130.8, 130.8, 130.8
            ),
            hasBeat = true
        ),
        BuiltInTrack(
            id = 4,
            title = "Cyber Sprint",
            mood = 1,
            noteDurationMs = 165,
            melody = doubleArrayOf(
                440.0, 523.3, 659.3, 523.3, 440.0, 659.3, 784.0, 659.3,
                392.0, 493.9, 587.3, 493.9, 392.0, 587.3, 698.5, 587.3,
                349.2, 440.0, 523.3, 440.0, 349.2, 523.3, 659.3, 523.3,
                329.6, 392.0, 493.9, 587.3, 659.3, 587.3, 493.9, 392.0
            ),
            bass = doubleArrayOf(
                110.0, 110.0, 110.0, 110.0, 130.8, 130.8, 130.8, 130.8,
                98.0, 98.0, 98.0, 98.0, 123.5, 123.5, 123.5, 123.5,
                87.3, 87.3, 87.3, 87.3, 110.0, 110.0, 110.0, 110.0,
                82.4, 82.4, 98.0, 98.0, 110.0, 110.0, 123.5, 123.5
            ),
            hasBeat = true
        ),
        BuiltInTrack(
            id = 5,
            title = "Golden Sunset",
            mood = 3,
            noteDurationMs = 280,
            melody = doubleArrayOf(
                349.2, 440.0, 523.3, 440.0, 392.0, 349.2, 329.6, 293.7,
                261.6, 329.6, 392.0, 523.3, 440.0, 392.0, 329.6, 261.6,
                293.7, 349.2, 440.0, 392.0, 349.2, 329.6, 293.7, 261.6,
                220.0, 261.6, 329.6, 392.0, 440.0, 392.0, 329.6, 293.7
            ),
            bass = doubleArrayOf(
                174.6, 174.6, 174.6, 174.6, 164.8, 164.8, 146.8, 146.8,
                130.8, 130.8, 130.8, 130.8, 110.0, 110.0, 110.0, 110.0,
                146.8, 146.8, 146.8, 146.8, 130.8, 130.8, 123.5, 123.5,
                110.0, 110.0, 110.0, 110.0, 130.8, 130.8, 146.8, 146.8
            ),
            hasBeat = false
        )
    )

    // Curated free, listener-supported, non-commercial online radio streams (SomaFM)
    val onlineStations: List<FreeOnlineStation> = listOf(
        FreeOnlineStation("Online Radio • Groove Salad", "https://ice1.somafm.com/groovesalad-128-mp3", 3),
        FreeOnlineStation("Online Radio • Synthwave Pop", "https://ice1.somafm.com/poptron-128-mp3", 1),
        FreeOnlineStation("Online Radio • Stadium Beats", "https://ice1.somafm.com/beatblender-128-mp3", 2)
    )

    @Volatile
    var isEnabled: Boolean = false
        private set

    @Volatile
    var playlistMode: Int = 0 // 0=Auto-DJ, 1=Arcade, 2=Stadium, 3=Chill
        private set

    @Volatile
    var onlineRadioEnabled: Boolean = false
        private set

    @Volatile
    private var preferredContextMood: Int = 0 // 0=Any, 1=Arcade, 2=Stadium, 3=Chill

    @Volatile
    private var activeTrackIndex: Int = 0

    @Volatile
    private var onlineStationIndex: Int = 0

    @Volatile
    private var skipRequested: Boolean = false

    private val _nowPlayingTitle = MutableStateFlow(builtInTracks.first().title)
    val nowPlayingTitle: StateFlow<String> = _nowPlayingTitle.asStateFlow()

    private val _isStreamingOnline = MutableStateFlow(false)
    val isStreamingOnline: StateFlow<Boolean> = _isStreamingOnline.asStateFlow()

    private var synthThread: Thread? = null
    private var mediaPlayer: MediaPlayer? = null

    @Synchronized
    fun setEnabled(turnOn: Boolean) {
        if (isEnabled == turnOn) return
        isEnabled = turnOn
        if (!turnOn) {
            stopOnlinePlayer()
            _isStreamingOnline.value = false
        } else {
            if (onlineRadioEnabled) {
                startOnlineStreamOrFallback()
            } else {
                ensureSynthThreadRunning()
            }
        }
    }

    @Synchronized
    fun setPlaylistMode(mode: Int) {
        val clamped = mode.coerceIn(0, 3)
        if (playlistMode == clamped) return
        playlistMode = clamped
        skipToNextTrack()
    }

    @Synchronized
    fun setOnlineRadioEnabled(enabled: Boolean) {
        if (onlineRadioEnabled == enabled) return
        onlineRadioEnabled = enabled
        if (!isEnabled) return
        if (enabled) {
            startOnlineStreamOrFallback()
        } else {
            stopOnlinePlayer()
            _isStreamingOnline.value = false
            ensureSynthThreadRunning()
        }
    }

    /**
     * Called when navigating between Hub, Dream Pitch Soccer, Puzzle, or Arcade games.
     * In Auto-DJ mode, smoothly nudges the playlist into a fitting track on the next switch or immediately if mood changed.
     */
    @Synchronized
    fun onAppContextChanged(mood: Int) {
        if (preferredContextMood == mood) return
        preferredContextMood = mood
        if (isEnabled && playlistMode == 0 && !_isStreamingOnline.value) {
            val matching = builtInTracks.filter { it.mood == mood }
            if (matching.isNotEmpty() && builtInTracks[activeTrackIndex].mood != mood) {
                activeTrackIndex = matching.first().id
                skipRequested = true
            }
        }
    }

    @Synchronized
    fun skipToNextTrack() {
        if (!isEnabled) return
        if (onlineRadioEnabled) {
            onlineStationIndex = (onlineStationIndex + 1) % onlineStations.size
            startOnlineStreamOrFallback()
            return
        }
        val pool = activeTrackPool()
        val pos = pool.indexOfFirst { it.id == activeTrackIndex }
        val next = pool[(pos + 1).mod(pool.size)]
        activeTrackIndex = next.id
        _nowPlayingTitle.value = next.title
        skipRequested = true
        ensureSynthThreadRunning()
    }

    private fun activeTrackPool(): List<BuiltInTrack> {
        val targetMood = when (playlistMode) {
            1, 2, 3 -> playlistMode
            else -> 0 // Auto-DJ rotates all 6 tracks!
        }
        val filtered = if (targetMood == 0) builtInTracks else builtInTracks.filter { it.mood == targetMood }
        return filtered.ifEmpty { builtInTracks }
    }

    @Synchronized
    private fun startOnlineStreamOrFallback() {
        stopOnlinePlayer()
        _isStreamingOnline.value = false
        // Keep built-in Auto-DJ playing seamlessly while connecting so music never stalls offline
        ensureSynthThreadRunning()
        val station = onlineStations[onlineStationIndex % onlineStations.size]
        _nowPlayingTitle.value = "Connecting: ${station.title}..."
        val attemptToken = System.nanoTime()
        lastStreamAttemptToken = attemptToken
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(station.url)
                setVolume(0.32f, 0.32f)
                setOnPreparedListener { player ->
                    synchronized(ArcadeMusicPlaylist) {
                        if (isEnabled && onlineRadioEnabled && lastStreamAttemptToken == attemptToken) {
                            _isStreamingOnline.value = true
                            _nowPlayingTitle.value = station.title
                            runCatching { player.start() }
                        } else {
                            runCatching { player.release() }
                        }
                    }
                }
                setOnCompletionListener {
                    synchronized(ArcadeMusicPlaylist) {
                        _isStreamingOnline.value = false
                        stopOnlinePlayer()
                        if (isEnabled) ensureSynthThreadRunning()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    // Seamless fallback to offline Auto-DJ tracks whenever offline or unavailable!
                    synchronized(ArcadeMusicPlaylist) {
                        _isStreamingOnline.value = false
                        stopOnlinePlayer()
                        if (isEnabled) ensureSynthThreadRunning()
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
            Thread({
                Thread.sleep(7000L)
                synchronized(ArcadeMusicPlaylist) {
                    if (lastStreamAttemptToken == attemptToken && !_isStreamingOnline.value) {
                        stopOnlinePlayer()
                        if (isEnabled) {
                            _nowPlayingTitle.value = builtInTracks.getOrNull(activeTrackIndex)?.title ?: "Auto-DJ"
                            ensureSynthThreadRunning()
                        }
                    }
                }
            }, "radio-watchdog").apply { isDaemon = true; start() }
        } catch (_: Throwable) {
            _isStreamingOnline.value = false
            stopOnlinePlayer()
            if (isEnabled) ensureSynthThreadRunning()
        }
    }

    @Volatile
    private var lastStreamAttemptToken: Long = 0L

    @Synchronized
    private fun stopOnlinePlayer() {
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
    }

    @Synchronized
    private fun ensureSynthThreadRunning() {
        if (synthThread?.isAlive == true) return
        synthThread = Thread({ runAutoDjSynthLoop() }, "arcade-auto-dj").apply {
            isDaemon = true
            start()
        }
    }

    private fun synthesizeTrackPcm(track: BuiltInTrack): ShortArray {
        val noteSamples = (SAMPLE_RATE * track.noteDurationMs) / 1000
        val total = track.melody.size * noteSamples
        val pcm = ShortArray(total)
        val fade = (noteSamples / 5).coerceAtLeast(1)
        var cursor = 0
        for (n in track.melody.indices) {
            val leadHz = track.melody[n]
            val bassHz = track.bass[n % track.bass.size]
            val harmHz = leadHz * 1.25 // warm major-3rd pad shimmer
            val isKickStep = track.hasBeat && (n % 4 == 0)
            for (i in 0 until noteSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val lead = sin(2.0 * PI * leadHz * t) * 0.44
                val bass = sin(2.0 * PI * bassHz * t) * 0.40
                val pad = sin(2.0 * PI * harmHz * t) * 0.16
                val kick = if (isKickStep && i < noteSamples / 3) {
                    val decay = 1.0 - (i.toDouble() / (noteSamples / 3))
                    sin(2.0 * PI * (120.0 * decay + 42.0) * t) * decay * 0.30
                } else 0.0
                val env = when {
                    i < fade -> i.toFloat() / fade
                    i > noteSamples - fade -> (noteSamples - i).toFloat() / fade
                    else -> 1f
                }.coerceIn(0f, 1f)
                val mix = (lead + bass + pad) * env + kick
                pcm[cursor++] = (mix * 0.095f * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return pcm
    }

    private fun runAutoDjSynthLoop() {
        runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuf * 2)
                .build()

            try {
                audioTrack.play()
                val chunk = 1024
                while (isEnabled && !_isStreamingOnline.value) {
                    val pool = activeTrackPool()
                    val track = pool.firstOrNull { it.id == activeTrackIndex } ?: pool.first()
                    activeTrackIndex = track.id
                    _nowPlayingTitle.value = track.title
                    skipRequested = false

                    val pcm = synthesizeTrackPcm(track)
                    // Play each track ~4 full bars (~26-32 seconds), then auto-switch to the next track!
                    val repeatsPerTrack = 4
                    var bar = 0
                    while (bar < repeatsPerTrack && isEnabled && !_isStreamingOnline.value && !skipRequested) {
                        var offset = 0
                        while (offset < pcm.size && isEnabled && !_isStreamingOnline.value && !skipRequested) {
                            val len = minOf(chunk, pcm.size - offset)
                            audioTrack.write(pcm, offset, len)
                            offset += len
                        }
                        bar++
                    }

                    // Auto-advance to the next track in the playlist!
                    if (isEnabled && !_isStreamingOnline.value && !skipRequested) {
                        val nextPool = activeTrackPool()
                        val idx = nextPool.indexOfFirst { it.id == activeTrackIndex }
                        activeTrackIndex = nextPool[(idx + 1).mod(nextPool.size)].id
                    }
                }
            } finally {
                runCatching { audioTrack.stop() }
                runCatching { audioTrack.release() }
            }
        }
    }
}
