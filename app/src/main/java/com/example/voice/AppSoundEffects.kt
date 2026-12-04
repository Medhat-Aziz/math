package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TAG = "AppSoundEffects"
private const val SAMPLE_RATE = 44100
private const val SFX_TRACK_VOLUME = 0.22f // Soft level compatible with speech and other media

class AppSoundEffects(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var enabled: Boolean = true

    // Pentatonic scale frequencies (C5..A6) for gentle counting cues
    private val countingScaleHz = doubleArrayOf(
        523.25, // 1: C5
        587.33, // 2: D5
        659.25, // 3: E5
        783.99, // 4: G5
        880.00, // 5: A5
        1046.50, // 6: C6
        1174.66, // 7: D6
        1318.51, // 8: E6
        1567.98, // 9: G6
        1760.00  // 10: A6
    )

    private val tapPcm: ByteArray by lazy {
        synthesizeTone(freqHz = 660.0, durationMs = 60, volume = 0.24, decayRate = 30.0)
    }

    private val successPcm: ByteArray by lazy {
        synthesizeSequence(
            notes = listOf(
                NoteSpec(523.25, 95, 0.28),
                NoteSpec(659.25, 95, 0.30),
                NoteSpec(783.99, 105, 0.30),
                NoteSpec(1046.50, 220, 0.32)
            ),
            gapMs = 20
        )
    }

    private val tryAgainPcm: ByteArray by lazy {
        synthesizeSequence(
            notes = listOf(
                NoteSpec(392.00, 120, 0.25),
                NoteSpec(329.63, 180, 0.25)
            ),
            gapMs = 30
        )
    }

    private val celebrationPcm: ByteArray by lazy {
        synthesizeSequence(
            notes = listOf(
                NoteSpec(523.25, 100, 0.28),
                NoteSpec(659.25, 100, 0.29),
                NoteSpec(783.99, 100, 0.30),
                NoteSpec(880.00, 105, 0.30),
                NoteSpec(1046.50, 280, 0.32)
            ),
            gapMs = 18
        )
    }

    private val micStartPcm: ByteArray by lazy {
        synthesizeSequence(
            notes = listOf(
                NoteSpec(587.33, 75, 0.26),
                NoteSpec(880.00, 115, 0.28)
            ),
            gapMs = 16
        )
    }

    private val micStopPcm: ByteArray by lazy {
        synthesizeSequence(
            notes = listOf(
                NoteSpec(783.99, 75, 0.24),
                NoteSpec(523.25, 105, 0.24)
            ),
            gapMs = 16
        )
    }

    fun playTap() {
        if (!enabled) return
        playBuffer(tapPcm)
    }

    fun playCountNote(step: Int) {
        if (!enabled) return
        val idx = (step - 1).coerceIn(0, countingScaleHz.lastIndex)
        val freq = countingScaleHz[idx]
        scope.launch {
            val pcm = synthesizeTone(freqHz = freq, durationMs = 130, volume = 0.26, decayRate = 16.0)
            playBufferSync(pcm)
        }
    }

    fun playSuccessFanfare() {
        if (!enabled) return
        playBuffer(successPcm)
    }

    fun playTryAgain() {
        if (!enabled) return
        playBuffer(tryAgainPcm)
    }

    fun playCelebration() {
        if (!enabled) return
        playBuffer(celebrationPcm)
    }

    fun playMicStart() {
        if (!enabled) return
        playBuffer(micStartPcm)
    }

    fun playMicStop() {
        if (!enabled) return
        playBuffer(micStopPcm)
    }

    fun boostMediaVolumeIfQuiet() {
        try {
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val minAudibleVol = (maxVol * 0.50f).toInt().coerceAtLeast(1).coerceAtMost(maxVol)
            if (curVol < minAudibleVol) {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, minAudibleVol, 0)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to adjust STREAM_MUSIC volume: ${e.message}")
        }
    }

    private fun playBuffer(pcm: ByteArray) {
        scope.launch {
            playBufferSync(pcm)
        }
    }

    private suspend fun playBufferSync(pcm: ByteArray) {
        if (pcm.isEmpty()) return
        var track: AudioTrack? = null
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(pcm.size)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.setVolume(SFX_TRACK_VOLUME)

            track.play()
            val durationMs = (pcm.size.toLong() * 1000L) / (SAMPLE_RATE * 2L)
            delay(durationMs + 100L)
        } catch (e: Exception) {
            Log.w(TAG, "Sound effect playback failed: ${e.message}")
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        scope.cancel()
    }

    private data class NoteSpec(val freqHz: Double, val durationMs: Int, val volume: Double)

    private fun synthesizeTone(
        freqHz: Double,
        durationMs: Int,
        volume: Double,
        decayRate: Double
    ): ByteArray {
        val sampleCount = (SAMPLE_RATE * durationMs) / 1000
        val out = ByteArray(sampleCount * 2)
        val attackSamples = (SAMPLE_RATE * 0.010).toInt().coerceAtLeast(1)

        for (i in 0 until sampleCount) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val env = attack * exp(-decayRate * t)
            // Soft warm marimba/bell timbre
            val wave = 0.78 * sin(2.0 * PI * freqHz * t) +
                0.18 * sin(2.0 * PI * freqHz * 2.0 * t) +
                0.04 * sin(2.0 * PI * freqHz * 3.0 * t)
            val shaped = (wave * volume * env).coerceIn(-0.45, 0.45)
            val pcmVal = (shaped * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i * 2] = (pcmVal and 0xFF).toByte()
            out[i * 2 + 1] = ((pcmVal shr 8) and 0xFF).toByte()
        }
        return out
    }

    private fun synthesizeSequence(notes: List<NoteSpec>, gapMs: Int): ByteArray {
        val gapBytes = ByteArray(((SAMPLE_RATE * gapMs) / 1000) * 2)
        val parts = notes.map { note ->
            synthesizeTone(note.freqHz, note.durationMs, note.volume, decayRate = 11.0)
        }
        val totalSize = parts.sumOf { it.size } + gapBytes.size * (parts.size - 1).coerceAtLeast(0)
        val result = ByteArray(totalSize)
        var offset = 0
        parts.forEachIndexed { idx, chunk ->
            System.arraycopy(chunk, 0, result, offset, chunk.size)
            offset += chunk.size
            if (idx < parts.lastIndex) {
                System.arraycopy(gapBytes, 0, result, offset, gapBytes.size)
                offset += gapBytes.size
            }
        }
        return result
    }
}
