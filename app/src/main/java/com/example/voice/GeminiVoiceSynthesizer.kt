package com.example.voice

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.audiofx.LoudnessEnhancer
import android.util.Log
import android.util.LruCache
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import kotlin.math.tanh

private const val TAG = "GeminiVoiceSynth"
private const val PRIMARY_TTS_TIMEOUT_MS = 5_500L
private const val FALLBACK_TTS_TIMEOUT_MS = 5_500L
private const val DEFAULT_PCM_RATE = 24000
private const val VOICE_LOUDNESS_GAIN_MB = 1150 // +11.5 dB clear speech boost

private data class CachedSpeechAudio(
    val sampleRate: Int,
    val pcmBytes: ByteArray
)

class GeminiVoiceSynthesizer {

    private val cache = LruCache<String, CachedSpeechAudio>(24)

    @Volatile
    private var activeTrack: AudioTrack? = null

    @Volatile
    private var cloudTtsDisabledAfterHardError = false

    @OptIn(PublicPreviewAPI::class)
    private fun buildTtsModel(modelName: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(
                    voice = Voice("Aoede")
                )
            }
        )

    private val primaryTtsModel by lazy {
        buildTtsModel("gemini-3.8-flash-tts")
    }

    private val fallbackTtsModel by lazy {
        buildTtsModel("gemini-3.1-flash-tts-preview")
    }

    private fun isTransientOrModelMissing(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || "403" in msg || "401" in msg) return false
            return true
        }
        return false
    }

    suspend fun speakNaturally(
        spokenText: String,
        onPlaybackStarted: () -> Unit,
        onPlaybackEnded: () -> Unit
    ): Boolean {
        val cleanText = spokenText.trim()
        if (cleanText.isBlank() || cloudTtsDisabledAfterHardError) return false

        val cached = cache.get(cleanText)
        if (cached != null) {
            return playPcmBuffer(cached.pcmBytes, cached.sampleRate, onPlaybackStarted, onPlaybackEnded)
        }

        val synthesized = try {
            synthesizeWithFallback(cleanText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Cloud human voice synthesis unavailable, falling back to local TTS: ${e.message}")
            null
        } ?: return false

        cache.put(cleanText, synthesized)
        return playPcmBuffer(synthesized.pcmBytes, synthesized.sampleRate, onPlaybackStarted, onPlaybackEnded)
    }

    private suspend fun synthesizeWithFallback(text: String): CachedSpeechAudio? {
        val prompt = content {
            text(
                "Lis à haute voix en français naturel, chaleureux, expressif et articulé pour un élève de 6 ans : $text"
            )
        }

        suspend fun fetchFromModel(model: GenerativeModel, timeoutMs: Long): CachedSpeechAudio? {
            return withTimeout(timeoutMs) {
                val pcmStream = ByteArrayOutputStream()
                var detectedRate = DEFAULT_PCM_RATE
                var firstChunk = true

                model.generateContentStream(prompt).collect { chunk ->
                    val parts = chunk.candidates.firstOrNull()?.content?.parts.orEmpty()
                    for (part in parts) {
                        if (part is InlineDataPart) {
                            val mime = part.mimeType.lowercase()
                            val rateMatch = Regex("rate=(\\d+)").find(mime)
                            if (rateMatch != null) {
                                detectedRate = rateMatch.groupValues[1].toIntOrNull() ?: DEFAULT_PCM_RATE
                            }
                            var bytes = part.inlineData
                            if (firstChunk && "wav" in mime && bytes.size > 44) {
                                bytes = bytes.copyOfRange(44, bytes.size)
                            }
                            firstChunk = false
                            if (bytes.isNotEmpty()) {
                                pcmStream.write(bytes)
                            }
                        }
                    }
                }
                val raw = pcmStream.toByteArray()
                if (raw.isEmpty()) null else CachedSpeechAudio(detectedRate, boostPcmGain(raw))
            }
        }

        try {
            return fetchFromModel(primaryTtsModel, PRIMARY_TTS_TIMEOUT_MS)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary TTS timed out, trying fallback TTS")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientOrModelMissing(e)) {
                cloudTtsDisabledAfterHardError = true
                throw e
            }
            Log.w(TAG, "Primary TTS failed (${e.message}), trying fallback TTS")
        }

        return try {
            fetchFromModel(fallbackTtsModel, FALLBACK_TTS_TIMEOUT_MS)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Fallback TTS failed: ${e.message}")
            null
        }
    }

    private fun boostPcmGain(raw: ByteArray): ByteArray {
        val sampleCount = raw.size / 2
        if (sampleCount == 0) return raw
        var peak = 1
        for (i in 0 until sampleCount) {
            val lo = raw[i * 2].toInt() and 0xFF
            val hi = raw[i * 2 + 1].toInt()
            val sample = kotlin.math.abs((hi shl 8) or lo)
            if (sample > peak) peak = sample
        }
        val normGain = (Short.MAX_VALUE * 0.92) / peak.toDouble()
        val effectiveGain = normGain.coerceIn(1.25, 2.8)

        val out = ByteArray(sampleCount * 2)
        for (i in 0 until sampleCount) {
            val lo = raw[i * 2].toInt() and 0xFF
            val hi = raw[i * 2 + 1].toInt()
            val sample = ((hi shl 8) or lo).toShort().toDouble() / Short.MAX_VALUE
            val boosted = tanh(sample * effectiveGain * 1.15) * 0.96
            val pcmVal = (boosted * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i * 2] = (pcmVal and 0xFF).toByte()
            out[i * 2 + 1] = ((pcmVal shr 8) and 0xFF).toByte()
        }
        return out
    }

    private suspend fun playPcmBuffer(
        pcmBytes: ByteArray,
        sampleRate: Int,
        onPlaybackStarted: () -> Unit,
        onPlaybackEnded: () -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        stopPlayback()
        var track: AudioTrack? = null
        var enhancer: LoudnessEnhancer? = null
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(maxOf(minBuf, pcmBytes.size.coerceAtMost(sampleRate * 4)))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            activeTrack = track
            track.setVolume(1.0f)

            enhancer = try {
                LoudnessEnhancer(track.audioSessionId).apply {
                    setTargetGain(VOICE_LOUDNESS_GAIN_MB)
                    enabled = true
                }
            } catch (_: Exception) {
                null
            }

            onPlaybackStarted()
            track.play()

            var offset = 0
            val chunkSize = 4096
            while (offset < pcmBytes.size && activeTrack === track) {
                currentCoroutineContext().ensureActive()
                val toWrite = minOf(chunkSize, pcmBytes.size - offset)
                val written = track.write(pcmBytes, offset, toWrite, AudioTrack.WRITE_BLOCKING)
                if (written <= 0) break
                offset += written
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "AudioTrack voice playback failed: ${e.message}")
            false
        } finally {
            try {
                enhancer?.release()
            } catch (_: Exception) {
            }
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
            if (activeTrack === track) {
                activeTrack = null
            }
            onPlaybackEnded()
        }
    }

    fun stopPlayback() {
        val current = activeTrack
        activeTrack = null
        try {
            current?.pause()
            current?.flush()
            current?.stop()
            current?.release()
        } catch (_: Exception) {
        }
    }
}
