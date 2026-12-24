package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.net.Uri
import android.util.Log
import com.example.data.Track
import com.example.data.TrackCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG = "LosslessAudioEngine"
private const val SAMPLE_RATE = 44100
private const val CHUNK_SAMPLES = 1024

data class PlaybackState(
    val currentTrack: Track = TrackCatalog.bundledTracks.first(),
    val playing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = TrackCatalog.bundledTracks.first().durationMs,
    val visualizerLevels: List<Float> = List(16) { 0.12f },
    val sleepTimerMinutes: Int? = null,
    val sleepRemainingSec: Int? = null,
    val localFileActive: Boolean = false
)

class LosslessAudioEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    @Volatile
    private var eqGainsDb: FloatArray = floatArrayOf(0f, 0f, 0f, 0f, 0f)

    @Volatile
    private var masterFade: Float = 1f

    private var synthJob: Job? = null
    private var sleepJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null

    fun setEqBands(bands: List<Int>) {
        val next = FloatArray(5) { idx -> bands.getOrElse(idx) { 0 }.coerceIn(-12, 12).toFloat() }
        eqGainsDb = next
        applyHardwareEqualizer(next)
    }

    private fun applyHardwareEqualizer(gainsDb: FloatArray) {
        val eq = equalizer ?: return
        try {
            val numBands = eq.numberOfBands.toInt()
            if (numBands <= 0) return
            for (i in 0 until numBands) {
                val mappedIdx = ((i.toFloat() / numBands) * gainsDb.size).toInt().coerceIn(0, gainsDb.lastIndex)
                val millibels = (gainsDb[mappedIdx] * 100f).toInt()
                val range = eq.bandLevelRange
                val clamped = millibels.coerceIn(range[0].toInt(), range[1].toInt()).toShort()
                eq.setBandLevel(i.toShort(), clamped)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Hardware EQ unavailable: ${e.message}")
        }
    }

    fun selectTrack(track: Track, autoPlay: Boolean = true) {
        stopPlaybackInternal()
        _state.value = _state.value.copy(
            currentTrack = track,
            positionMs = 0L,
            durationMs = track.durationMs,
            playing = false,
            localFileActive = track.localUriString != null
        )
        if (autoPlay) {
            play()
        }
    }

    fun loadLocalAudioUri(uri: Uri, displayName: String) {
        stopPlaybackInternal()
        val track = Track(
            id = "local_${uri.hashCode()}",
            title = displayName.substringBeforeLast('.').ifBlank { "Local Lossless Track" },
            artist = "Device Library",
            album = "Imported Audio",
            formatBadge = displayName.substringAfterLast('.', "FLAC").uppercase().take(4),
            sampleRateLabel = "Direct Playback",
            durationMs = 180_000L,
            artRes = TrackCatalog.bundledTracks.first().artRes,
            mood = "Custom",
            baseFreqs = emptyList(),
            lyrics = listOf(
                com.example.data.LyricLine(0L, "Playing imported local audio file"),
                com.example.data.LyricLine(15_000L, "Hardware equalizer active on output session"),
                com.example.data.LyricLine(30_000L, "Zero cloud bandwidth — pure device playback")
            ),
            localUriString = uri.toString()
        )
        _state.value = _state.value.copy(
            currentTrack = track,
            positionMs = 0L,
            durationMs = track.durationMs,
            playing = false,
            localFileActive = true
        )
        play()
    }

    fun togglePlayPause() {
        if (_state.value.playing) pause() else play()
    }

    fun play() {
        if (_state.value.playing) return
        masterFade = 1f
        val track = _state.value.currentTrack
        _state.value = _state.value.copy(playing = true)

        if (track.localUriString != null) {
            startMediaPlayer(Uri.parse(track.localUriString), _state.value.positionMs)
        } else {
            startSynthEngine(track)
        }
    }

    fun pause() {
        stopPlaybackInternal()
        _state.value = _state.value.copy(
            playing = false,
            visualizerLevels = List(16) { 0.08f }
        )
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs)
        _state.value = _state.value.copy(positionMs = clamped)
        try {
            mediaPlayer?.seekTo(clamped.toInt())
        } catch (_: Exception) {
        }
    }

    fun skipNext() {
        val tracks = TrackCatalog.bundledTracks
        val idx = tracks.indexOfFirst { it.id == _state.value.currentTrack.id }
        val next = tracks.getOrElse((idx + 1) % tracks.size) { tracks.first() }
        selectTrack(next, autoPlay = _state.value.playing)
    }

    fun skipPrevious() {
        if (_state.value.positionMs > 4_000L) {
            seekTo(0L)
            return
        }
        val tracks = TrackCatalog.bundledTracks
        val idx = tracks.indexOfFirst { it.id == _state.value.currentTrack.id }
        val prevIdx = if (idx <= 0) tracks.lastIndex else idx - 1
        selectTrack(tracks[prevIdx], autoPlay = _state.value.playing)
    }

    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        sleepJob = null
        if (minutes == null || minutes <= 0) {
            masterFade = 1f
            _state.value = _state.value.copy(sleepTimerMinutes = null, sleepRemainingSec = null)
            return
        }
        val totalSec = minutes * 60
        _state.value = _state.value.copy(sleepTimerMinutes = minutes, sleepRemainingSec = totalSec)
        sleepJob = scope.launch {
            var remaining = totalSec
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining--
                masterFade = if (remaining < 10) (remaining / 10f).coerceIn(0.05f, 1f) else 1f
                _state.value = _state.value.copy(sleepRemainingSec = remaining)
            }
            if (isActive && remaining <= 0) {
                pause()
                masterFade = 1f
                _state.value = _state.value.copy(sleepTimerMinutes = null, sleepRemainingSec = null)
            }
        }
    }

    private fun startMediaPlayer(uri: Uri, startPosMs: Long) {
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                prepare()
                seekTo(startPosMs.toInt())
                start()
            }
            mediaPlayer = mp
            _state.value = _state.value.copy(durationMs = mp.duration.toLong().coerceAtLeast(1000L))
            try {
                equalizer = Equalizer(0, mp.audioSessionId).apply { enabled = true }
                applyHardwareEqualizer(eqGainsDb)
            } catch (e: Exception) {
                Log.w(TAG, "Equalizer init skipped: ${e.message}")
            }
            synthJob = scope.launch {
                var phase = 0f
                while (isActive && _state.value.playing) {
                    val pos = try { mp.currentPosition.toLong() } catch (_: Exception) { _state.value.positionMs }
                    val isPlayingNow = try { mp.isPlaying } catch (_: Exception) { false }
                    if (!isPlayingNow && pos >= _state.value.durationMs - 400L) {
                        pause()
                        break
                    }
                    phase += 0.35f
                    val levels = List(16) { i ->
                        val bandBoost = 1f + (eqGainsDb[(i * 5) / 16] / 24f)
                        ((0.28f + 0.42f * abs(sin(phase + i * 0.45f))) * bandBoost).coerceIn(0.08f, 0.98f)
                    }
                    _state.value = _state.value.copy(positionMs = pos, visualizerLevels = levels)
                    delay(80L)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start local audio playback", e)
            pause()
        }
    }

    private fun startSynthEngine(track: Track) {
        val freqs = track.baseFreqs.ifEmpty { listOf(146.83, 220.0, 293.66, 349.23, 440.0) }
        synthJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(CHUNK_SAMPLES * 4)

            val audioTrack: AudioTrack? = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf.coerceAtMost(131072)) // Cap buffer for low RAM footprint
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                    .also { it.play() }
            } catch (e: Exception) {
                Log.w(TAG, "AudioTrack unavailable on this runtime; visual timer only: ${e.message}")
                null
            }

            val pcm = ShortArray(CHUNK_SAMPLES * 2)
            var sampleCursor = (_state.value.positionMs * SAMPLE_RATE) / 1000L
            var lastUiEmitMs = 0L

            try {
                while (isActive && _state.value.playing) {
                    val gains = eqGainsDb
                    val fade = masterFade
                    val linearGains = FloatArray(5) { idx ->
                        10.0.pow(gains[idx] / 20.0).toFloat().coerceIn(0.25f, 2.2f)
                    }

                    var sumSq = 0.0
                    for (i in 0 until CHUNK_SAMPLES) {
                        val t = (sampleCursor + i).toDouble() / SAMPLE_RATE.toDouble()
                        // Slow breathing ambient harmonic bed
                        val lfo = 0.72 + 0.28 * sin(2.0 * PI * 0.14 * t)
                        val chordShift = when (((t / 6.0).toInt()) % 4) {
                            0 -> 1.0
                            1 -> 1.12246 // whole step up
                            2 -> 0.89089 // whole step down
                            else -> 0.94387
                        }

                        var left = 0.0
                        var right = 0.0
                        for (b in freqs.indices) {
                            val g = linearGains[b.coerceAtMost(4)]
                            val env = 0.65 + 0.35 * sin(2.0 * PI * (0.09 + b * 0.04) * t)
                            val f = freqs[b] * chordShift
                            val wave = sin(2.0 * PI * f * t)
                            val panL = 0.85 - (b * 0.08)
                            val panR = 0.55 + (b * 0.08)
                            left += wave * g * env * panL
                            right += wave * g * env * panR
                        }
                        val normL = (left * 0.065 * lfo * fade).coerceIn(-0.92, 0.92)
                        val normR = (right * 0.065 * lfo * fade).coerceIn(-0.92, 0.92)
                        pcm[i * 2] = (normL * Short.MAX_VALUE).toInt().toShort()
                        pcm[i * 2 + 1] = (normR * Short.MAX_VALUE).toInt().toShort()
                        sumSq += normL * normL
                    }

                    sampleCursor += CHUNK_SAMPLES
                    if (audioTrack != null) {
                        audioTrack.write(pcm, 0, pcm.size)
                    } else {
                        delay((CHUNK_SAMPLES * 1000L) / SAMPLE_RATE)
                    }

                    val posMs = (sampleCursor * 1000L) / SAMPLE_RATE
                    if (posMs >= track.durationMs) {
                        skipNext()
                        break
                    }
                    if (posMs - lastUiEmitMs >= 75L || lastUiEmitMs == 0L) {
                        lastUiEmitMs = posMs
                        val rms = sqrt(sumSq / CHUNK_SAMPLES).toFloat()
                        val tSec = sampleCursor.toFloat() / SAMPLE_RATE.toFloat()
                        val levels = List(16) { bar ->
                            val bandIdx = (bar * 5) / 16
                            val g = linearGains[bandIdx]
                            val shape = 0.45f + 0.55f * abs(sin(tSec * (2.6f + bar * 0.18f) + bar * 0.5f))
                            (rms * 3.1f * g * shape).coerceIn(0.10f, 0.98f)
                        }
                        _state.value = _state.value.copy(
                            positionMs = posMs,
                            visualizerLevels = levels
                        )
                    }
                }
            } finally {
                try {
                    audioTrack?.pause()
                    audioTrack?.flush()
                    audioTrack?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun stopPlaybackInternal() {
        synthJob?.cancel()
        synthJob = null
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun release() {
        sleepJob?.cancel()
        stopPlaybackInternal()
    }
}
