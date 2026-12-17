package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.data.GameSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType {
    SKULL_WHOOSH,
    GATLING_RIP,
    SCYTHE_RING,
    CHAIN_REEL,
    PORTAL_HUM,
    COIN_CHIME,
    UI_TICK,
    DENY_TICK,
    ULT_BOOM,
    HIT_THUD,
    LEVEL_UP
}

data class MusicTrackItem(
    val title: String,
    val uri: Uri,
)

class SynthAudioEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sfxExecutor = Executors.newSingleThreadExecutor()

    private val _nowPlaying = MutableStateFlow("Cathedral Organ Drone (Synthesized)")
    val nowPlaying: StateFlow<String> = _nowPlaying.asStateFlow()

    private val _trackCount = MutableStateFlow(0)
    val trackCount: StateFlow<Int> = _trackCount.asStateFlow()

    private var settings = GameSettings()
    private var droneJob: Job? = null
    private var droneTrack: AudioTrack? = null

    private var mediaPlayer: MediaPlayer? = null
    private var playlist: List<MusicTrackItem> = emptyList()
    private var currentTrackIndex = 0
    private var lastSfxMs = mutableMapOf<SfxType, Long>()

    private val sfxBuffers: Map<SfxType, ShortArray> by lazy {
        SfxType.entries.associateWith { synthesizeSfx(it) }
    }

    fun start() {
        // Warm up PCM buffers on background executor
        sfxExecutor.execute { sfxBuffers.size }
        refreshMusicSource()
    }

    fun updateSettings(newSettings: GameSettings) {
        val uriChanged = newSettings.customMusicUri != settings.customMusicUri
        settings = newSettings
        val effMusic = if (settings.isMuted) 0f else settings.musicVolume
        droneTrack?.setVolume(effMusic)
        runCatching { mediaPlayer?.setVolume(effMusic, effMusic) }
        if (uriChanged) {
            refreshMusicSource()
        }
    }

    fun refreshMusicSource() {
        val uriStr = settings.customMusicUri
        if (uriStr != null) {
            val loaded = enumerateMp3s(Uri.parse(uriStr))
            if (loaded.isNotEmpty()) {
                playlist = loaded.shuffled()
                _trackCount.value = playlist.size
                currentTrackIndex = 0
                stopSynthDrone()
                playMp3At(currentTrackIndex)
                return
            }
        }
        playlist = emptyList()
        _trackCount.value = 0
        stopMediaPlayer()
        _nowPlaying.value = "Cathedral Organ Drone (Synthesized)"
        startSynthDrone()
    }

    fun nextTrack() {
        if (playlist.isEmpty()) return
        currentTrackIndex = (currentTrackIndex + 1) % playlist.size
        playMp3At(currentTrackIndex)
    }

    fun shuffleTracks() {
        if (playlist.isEmpty()) return
        playlist = playlist.shuffled()
        currentTrackIndex = 0
        playMp3At(0)
    }

    private fun enumerateMp3s(treeUri: Uri): List<MusicTrackItem> {
        return runCatching {
            val root = DocumentFile.fromTreeUri(context, treeUri) ?: return emptyList()
            val out = mutableListOf<MusicTrackItem>()
            fun walk(dir: DocumentFile, depth: Int) {
                if (depth > 2) return
                for (child in dir.listFiles()) {
                    if (child.isDirectory) {
                        walk(child, depth + 1)
                    } else if (child.isFile) {
                        val name = child.name.orEmpty()
                        val mime = child.type.orEmpty()
                        if (name.endsWith(".mp3", ignoreCase = true) || mime.contains("mpeg") || mime.contains("mp3")) {
                            out.add(MusicTrackItem(name.removeSuffix(".mp3"), child.uri))
                        }
                    }
                }
            }
            walk(root, 0)
            out
        }.getOrDefault(emptyList())
    }

    private fun playMp3At(index: Int) {
        if (index !in playlist.indices) return
        val item = playlist[index]
        stopMediaPlayer()
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, item.uri)
                val vol = if (settings.isMuted) 0f else settings.musicVolume
                setVolume(vol, vol)
                setOnCompletionListener { nextTrack() }
                setOnErrorListener { _, _, _ ->
                    nextTrack()
                    true
                }
                prepareAsync()
                setOnPreparedListener { start() }
            }
            mediaPlayer = mp
            _nowPlaying.value = item.title
        }.onFailure {
            _nowPlaying.value = "Cathedral Organ Drone (Synthesized)"
            startSynthDrone()
        }
    }

    private fun stopMediaPlayer() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    private fun startSynthDrone() {
        if (droneJob?.isActive == true) return
        droneJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 22050
            val chunkSamples = sampleRate / 2
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSamples * 2)

            val track = runCatching {
                AudioTrack.Builder()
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
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            droneTrack = track
            val vol = if (settings.isMuted) 0f else settings.musicVolume
            track.setVolume(vol)
            runCatching { track.play() }

            val buf = ShortArray(chunkSamples)
            var tSec = 0.0
            val dt = 1.0 / sampleRate
            // Gothic C-Phrygian organ chord frequencies: C2 (65.41Hz), G2 (98.0Hz), C3 (130.81Hz), Db3 (138.59Hz shimmer), G3 (196Hz)
            while (isActive) {
                for (i in 0 until chunkSamples) {
                    val lfo = 0.5 + 0.5 * sin(2.0 * PI * 0.11 * tSec)
                    val breath = 0.65 + 0.35 * sin(2.0 * PI * 0.05 * tSec)
                    val c2 = sin(2.0 * PI * 65.41 * tSec) * 0.38
                    val g2 = sin(2.0 * PI * 98.00 * tSec) * 0.25
                    val c3 = sin(2.0 * PI * 130.81 * tSec) * 0.18
                    val db3 = sin(2.0 * PI * 138.59 * tSec) * (0.07 * lfo)
                    val g3 = sin(2.0 * PI * 196.00 * tSec) * (0.06 * (1.0 - lfo * 0.5))
                    val sample = ((c2 + g2 + c3 + db3 + g3) * breath * 0.42 * 32767.0)
                        .toInt().coerceIn(-32767, 32767).toShort()
                    buf[i] = sample
                    tSec += dt
                }
                val written = runCatching { track.write(buf, 0, chunkSamples) }.getOrDefault(-1)
                if (written < 0) break
            }
            runCatching {
                track.stop()
                track.release()
            }
            if (droneTrack === track) droneTrack = null
        }
    }

    private fun stopSynthDrone() {
        droneJob?.cancel()
        droneJob = null
    }

    fun playSfx(type: SfxType) {
        if (settings.isMuted || settings.sfxVolume <= 0.02f) return
        val now = System.currentTimeMillis()
        val minInterval = when (type) {
            SfxType.HIT_THUD, SfxType.GATLING_RIP -> 45L
            SfxType.SKULL_WHOOSH, SfxType.SCYTHE_RING -> 65L
            else -> 30L
        }
        val prev = lastSfxMs[type] ?: 0L
        if (now - prev < minInterval) return
        lastSfxMs[type] = now

        val gain = settings.sfxVolume.coerceIn(0f, 1f)
        sfxExecutor.execute {
            val pcm = sfxBuffers[type] ?: return@execute
            val sampleRate = 22050
            val track = runCatching {
                AudioTrack.Builder()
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
                    .setBufferSizeInBytes((pcm.size * 2).coerceAtLeast(1024))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            }.getOrNull() ?: return@execute

            runCatching {
                track.write(pcm, 0, pcm.size)
                track.setVolume(gain)
                track.play()
                Thread.sleep((pcm.size * 1000L) / sampleRate + 25L)
                track.stop()
                track.release()
            }
        }
    }

    private fun synthesizeSfx(type: SfxType): ShortArray {
        val sr = 22050
        val dur = when (type) {
            SfxType.UI_TICK -> 0.05
            SfxType.DENY_TICK -> 0.14
            SfxType.COIN_CHIME -> 0.24
            SfxType.HIT_THUD -> 0.09
            SfxType.SKULL_WHOOSH -> 0.22
            SfxType.GATLING_RIP -> 0.10
            SfxType.SCYTHE_RING -> 0.26
            SfxType.CHAIN_REEL -> 0.28
            SfxType.PORTAL_HUM -> 0.55
            SfxType.ULT_BOOM -> 0.65
            SfxType.LEVEL_UP -> 0.48
        }
        val n = (sr * dur).toInt()
        val out = ShortArray(n)
        val rng = Random(type.ordinal * 917)
        for (i in 0 until n) {
            val t = i.toDouble() / sr
            val norm = i.toDouble() / n
            val v = when (type) {
                SfxType.UI_TICK -> sin(2 * PI * 920.0 * t) * exp(-norm * 10.0) * 0.45
                SfxType.DENY_TICK -> {
                    val f = if (norm < 0.45) 180.0 else 130.0
                    sin(2 * PI * f * t) * exp(-norm * 4.5) * 0.55
                }
                SfxType.COIN_CHIME -> {
                    val f = if (norm < 0.35) 1318.5 else 1760.0
                    (sin(2 * PI * f * t) + 0.35 * sin(2 * PI * f * 2.0 * t)) * exp(-norm * 5.0) * 0.5
                }
                SfxType.HIT_THUD -> {
                    val f = 140.0 * (1.0 - norm * 0.6)
                    (sin(2 * PI * f * t) + (rng.nextDouble() * 2 - 1) * 0.25) * exp(-norm * 9.0) * 0.5
                }
                SfxType.SKULL_WHOOSH -> {
                    val noise = (rng.nextDouble() * 2 - 1) * 0.4
                    val tone = sin(2 * PI * (340.0 - 180.0 * norm) * t) * 0.45
                    (noise + tone) * exp(-norm * 4.0)
                }
                SfxType.GATLING_RIP -> {
                    val noise = (rng.nextDouble() * 2 - 1) * 0.55
                    val punch = sin(2 * PI * 220.0 * (1.0 - norm) * t) * 0.45
                    (noise + punch) * exp(-norm * 8.0)
                }
                SfxType.SCYTHE_RING -> {
                    val f1 = 880.0 + 180.0 * (1.0 - norm)
                    val f2 = 1320.0
                    (sin(2 * PI * f1 * t) * 0.5 + sin(2 * PI * f2 * t) * 0.3) * exp(-norm * 4.2)
                }
                SfxType.CHAIN_REEL -> {
                    val rattle = sin(2 * PI * 42.0 * t) * (rng.nextDouble() * 0.6 + 0.2)
                    val clink = sin(2 * PI * 1480.0 * t) * 0.35
                    (rattle + clink) * exp(-norm * 3.5)
                }
                SfxType.PORTAL_HUM -> {
                    (sin(2 * PI * 110.0 * t) * 0.5 + sin(2 * PI * 165.0 * t) * 0.35 + sin(2 * PI * 220.0 * t) * 0.2) *
                        sin(PI * norm) * 0.65
                }
                SfxType.ULT_BOOM -> {
                    val sub = sin(2 * PI * (95.0 - 55.0 * norm) * t) * 0.65
                    val crackle = (rng.nextDouble() * 2 - 1) * 0.35
                    (sub + crackle) * exp(-norm * 2.8)
                }
                SfxType.LEVEL_UP -> {
                    val f = when {
                        norm < 0.33 -> 523.25
                        norm < 0.66 -> 659.25
                        else -> 783.99
                    }
                    (sin(2 * PI * f * t) + 0.3 * sin(2 * PI * f * 2 * t)) * exp(-norm * 2.4) * 0.5
                }
            }
            out[i] = (v * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    fun release() {
        stopSynthDrone()
        stopMediaPlayer()
        sfxExecutor.shutdownNow()
    }
}
