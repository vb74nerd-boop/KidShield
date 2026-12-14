package com.example.data.ai

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

class PolyphonicSynthEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null
    private var activeAudioTrack: AudioTrack? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _activeTrackId = MutableStateFlow<Long?>(null)
    val activeTrackId: StateFlow<Long?> = _activeTrackId.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    fun play(track: GeneratedTrack, loop: Boolean = true) {
        stop()
        _activeTrackId.value = track.id
        _isPlaying.value = true
        _progress.value = 0f

        playbackJob = scope.launch {
            val sampleRate = 22050
            val pcmSamples = synthesizeTrackPcm(track, sampleRate)
            val minBufferBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
                .setBufferSizeInBytes(minBufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            activeAudioTrack = audioTrack
            audioTrack.play()

            val chunkSize = 1024
            try {
                do {
                    var offset = 0
                    while (offset < pcmSamples.size && isActive) {
                        val toWrite = minOf(chunkSize, pcmSamples.size - offset)
                        audioTrack.write(pcmSamples, offset, toWrite)
                        offset += toWrite
                        _progress.value = offset.toFloat() / pcmSamples.size.toFloat()
                    }
                } while (loop && isActive)
            } finally {
                runCatching {
                    audioTrack.stop()
                    audioTrack.release()
                }
                if (activeAudioTrack == audioTrack) {
                    activeAudioTrack = null
                }
                _isPlaying.value = false
                _progress.value = 0f
            }
        }
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        runCatching {
            activeAudioTrack?.pause()
            activeAudioTrack?.flush()
            activeAudioTrack?.release()
        }
        activeAudioTrack = null
        _isPlaying.value = false
        _progress.value = 0f
    }

    private fun synthesizeTrackPcm(track: GeneratedTrack, sampleRate: Int): ShortArray {
        val secondsPerBeat = 60.0 / track.bpm.coerceIn(50, 170)
        val totalSamples = (track.totalBeats * secondsPerBeat * sampleRate).toInt().coerceAtLeast(sampleRate)
        val mix = DoubleArray(totalSamples)

        // Render melody notes
        var cursorSample = 0
        for (i in track.notesMidi.indices) {
            val midi = track.notesMidi[i]
            val beats = track.durationsBeats.getOrElse(i) { 1.0 }
            val noteSamples = (beats * secondsPerBeat * sampleRate).toInt().coerceAtLeast(1)
            val freq = midiToHz(midi)

            for (s in 0 until noteSamples) {
                val idx = cursorSample + s
                if (idx >= totalSamples) break
                val t = s.toDouble() / sampleRate
                val durSec = noteSamples.toDouble() / sampleRate
                val env = computeEnvelope(t, durSec, track.waveformStyle)
                val wave = computeTimbre(freq, t, track.waveformStyle)
                mix[idx] += wave * env * 0.45
            }
            cursorSample += noteSamples
        }

        // Render warm bass foundation across bars
        val bassCount = track.bassMidi.size.coerceAtLeast(1)
        val bassSpanSamples = (totalSamples / bassCount).coerceAtLeast(1)
        for (b in 0 until bassCount) {
            val bassFreq = midiToHz(track.bassMidi[b])
            val start = b * bassSpanSamples
            val end = if (b == bassCount - 1) totalSamples else (start + bassSpanSamples)
            for (idx in start until end) {
                val t = (idx - start).toDouble() / sampleRate
                val spanSec = (end - start).toDouble() / sampleRate
                val env = computeEnvelope(t, spanSec, "SINE_PAD")
                val sub = sin(2.0 * PI * bassFreq * t) * 0.7 + sin(4.0 * PI * bassFreq * t) * 0.2
                mix[idx] += sub * env * 0.30
            }
        }

        // Soft limit & convert to 16-bit PCM
        val pcm = ShortArray(totalSamples)
        for (i in mix.indices) {
            val clipped = (mix[i] * 0.85).coerceIn(-0.98, 0.98)
            pcm[i] = (clipped * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }

    private fun computeTimbre(freq: Double, t: Double, style: String): Double {
        return when (style) {
            "CHIME_BELL" -> {
                sin(2.0 * PI * freq * t) * 0.65 +
                    sin(2.0 * PI * freq * 2.0 * t) * 0.25 +
                    sin(2.0 * PI * freq * 3.0 * t) * 0.10
            }
            "WARM_PLUCK" -> {
                sin(2.0 * PI * freq * t) * 0.55 +
                    sin(2.0 * PI * freq * 2.0 * t) * 0.30 * exp(-t * 5.0) +
                    sin(2.0 * PI * freq * 3.0 * t) * 0.15 * exp(-t * 8.0)
            }
            "SYNTH_LEAD" -> {
                val f1 = sin(2.0 * PI * freq * t)
                val f2 = sin(2.0 * PI * freq * 1.004 * t)
                val f3 = sin(2.0 * PI * freq * 2.0 * t) * 0.25
                (f1 + f2) * 0.4 + f3
            }
            else -> { // SINE_PAD
                sin(2.0 * PI * freq * t) * 0.75 +
                    sin(2.0 * PI * freq * 0.5 * t) * 0.25
            }
        }
    }

    private fun computeEnvelope(t: Double, duration: Double, style: String): Double {
        val attack = if (style == "SINE_PAD") 0.08 else 0.015
        val attackEnv = (t / attack).coerceIn(0.0, 1.0)
        val releaseStart = (duration - 0.06).coerceAtLeast(0.0)
        val releaseEnv = if (t > releaseStart) {
            ((duration - t) / 0.06).coerceIn(0.0, 1.0)
        } else {
            1.0
        }
        val decayRate = when (style) {
            "CHIME_BELL" -> 2.8
            "WARM_PLUCK" -> 3.6
            "SYNTH_LEAD" -> 1.1
            else -> 0.5
        }
        return attackEnv * releaseEnv * exp(-t * decayRate)
    }

    private fun midiToHz(midi: Int): Double {
        return 440.0 * 2.0.pow((midi - 69) / 12.0)
    }
}
