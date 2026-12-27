package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import com.example.model.EqPreset
import com.example.model.TrackItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Dual-mode audio engine:
 * 1) Plays real synthesized ambient synth audio via AudioTrack (zero external network dependency).
 * 2) Plays real local audio files chosen by the user via Android SAF / OpenDocument using MediaPlayer.
 */
class AudioEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var synthJob: Job? = null
    private var audioTrack: AudioTrack? = null
    private var mediaPlayer: MediaPlayer? = null

    @Volatile
    private var currentVolume: Float = 0.72f

    @Volatile
    private var currentEq: EqPreset = EqPreset.FLAT

    @Volatile
    private var pausedSampleOffset: Long = 0L

    fun setVolume(volume: Float) {
        currentVolume = volume.coerceIn(0f, 1f)
        runCatching {
            mediaPlayer?.setVolume(currentVolume, currentVolume)
        }
    }

    fun setEqPreset(preset: EqPreset) {
        currentEq = preset
    }

    fun play(track: TrackItem, startSec: Int, onError: (String) -> Unit, onComplete: () -> Unit) {
        stopInternal()
        if (track.isCustomLocalFile && !track.localUri.isNullOrBlank()) {
            playLocalAudio(Uri.parse(track.localUri), startSec, onError, onComplete)
        } else {
            playSynthTrack(track, startSec)
        }
    }

    fun seekTo(track: TrackItem, sec: Int, wasPlaying: Boolean, onError: (String) -> Unit, onComplete: () -> Unit) {
        pausedSampleOffset = sec.toLong() * SAMPLE_RATE
        if (track.isCustomLocalFile) {
            runCatching { mediaPlayer?.seekTo(sec * 1000) }
        } else if (wasPlaying) {
            playSynthTrack(track, sec)
        }
    }

    fun pause() {
        stopSynth()
        runCatching {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
        }
    }

    fun stop() {
        pausedSampleOffset = 0L
        stopInternal()
    }

    fun release() {
        stopInternal()
        scope.cancel()
    }

    private fun playLocalAudio(
        uri: Uri,
        startSec: Int,
        onError: (String) -> Unit,
        onComplete: () -> Unit,
    ) {
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                setVolume(currentVolume, currentVolume)
                setOnCompletionListener { onComplete() }
                prepare()
                if (startSec > 0) seekTo(startSec * 1000)
                start()
            }
            mediaPlayer = mp
        }.onFailure { e ->
            onError("Não foi possível reproduzir o áudio selecionado (${e.javaClass.simpleName}).")
        }
    }

    private fun playSynthTrack(track: TrackItem, startSec: Int) {
        stopSynth()
        pausedSampleOffset = startSec.toLong() * SAMPLE_RATE
        synthJob = scope.launch {
            val minBuffer = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(SAMPLE_RATE / 4)

            val trackObj = runCatching {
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
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuffer)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            audioTrack = trackObj
            runCatching { trackObj.play() }.onFailure { return@launch }

            val chunkSize = 1024
            val buffer = ShortArray(chunkSize)
            var sampleIndex = pausedSampleOffset

            val f1 = track.baseFreqHz
            val f2 = track.secondaryFreqHz

            try {
                while (isActive) {
                    val vol = currentVolume * 0.28f
                    val (bassGain, midGain, highGain) = when (currentEq) {
                        EqPreset.FLAT -> Triple(1.0, 0.85, 0.45)
                        EqPreset.BASS -> Triple(1.5, 0.7, 0.3)
                        EqPreset.CRYSTAL -> Triple(0.65, 0.9, 1.0)
                        EqPreset.NEON -> Triple(1.15, 1.1, 0.9)
                    }
                    for (i in 0 until chunkSize) {
                        val t = sampleIndex.toDouble() / SAMPLE_RATE.toDouble()
                        val lfo = 0.72 + 0.28 * sin(2.0 * PI * 0.18 * t)
                        val pulse = 0.85 + 0.15 * sin(2.0 * PI * 0.5 * t)
                        val sub = sin(2.0 * PI * (f1 * 0.5) * t) * 0.42 * bassGain
                        val main = sin(2.0 * PI * f1 * t) * 0.38 * midGain * lfo
                        val fifth = sin(2.0 * PI * f2 * t) * 0.25 * midGain * pulse
                        val shimmer = sin(2.0 * PI * (f2 * 2.0) * t) * 0.11 * highGain * lfo
                        val normalized = ((sub + main + fifth + shimmer) * 0.55).coerceIn(-0.98, 0.98)
                        buffer[i] = (normalized * vol * Short.MAX_VALUE).toInt().toShort()
                        sampleIndex++
                    }
                    pausedSampleOffset = sampleIndex
                    val written = runCatching { trackObj.write(buffer, 0, chunkSize) }.getOrDefault(-1)
                    if (written < 0) break
                }
            } finally {
                runCatching {
                    trackObj.pause()
                    trackObj.flush()
                    trackObj.release()
                }
                if (audioTrack === trackObj) audioTrack = null
            }
        }
    }

    private fun stopSynth() {
        synthJob?.cancel()
        synthJob = null
        audioTrack?.let { tr ->
            runCatching {
                tr.pause()
                tr.flush()
                tr.release()
            }
        }
        audioTrack = null
    }

    private fun stopInternal() {
        stopSynth()
        mediaPlayer?.let { mp ->
            runCatching {
                mp.stop()
                mp.release()
            }
        }
        mediaPlayer = null
    }

    companion object {
        private const val SAMPLE_RATE = 22050

        val builtInTracks: List<TrackItem> = listOf(
            TrackItem("trk_1", "Neon Horizon (Ambient)", "RAT Synth Lab", 180, 174.0, 261.63),
            TrackItem("trk_2", "Obsidian Pulse", "Core Oscillator", 210, 146.83, 220.0),
            TrackItem("trk_3", "Quantum Drift", "Holo Acoustics", 195, 196.0, 293.66),
            TrackItem("trk_4", "Deep Blue Signal", "Neural Waves", 240, 130.81, 196.0),
        )
    }
}
