package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

private const val TAG = "FrenchVoiceAssistant"

class FrenchVoiceAssistant(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val soundEffects = AppSoundEffects(appContext)
    private val geminiSynthesizer = GeminiVoiceSynthesizer()

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var activeSpeechJob: Job? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _lastRecognizedText = MutableStateFlow<String?>(null)
    val lastRecognizedText: StateFlow<String?> = _lastRecognizedText.asStateFlow()

    private val _voiceStatusError = MutableStateFlow<String?>(null)
    val voiceStatusError: StateFlow<String?> = _voiceStatusError.asStateFlow()

    private val _loudModeEnabled = MutableStateFlow(true)
    val loudModeEnabled: StateFlow<Boolean> = _loudModeEnabled.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                configureLocalHumanVoice(engine)
                ttsReady = true
            } else {
                Log.w(TAG, "TTS initialization failed with status=$status")
            }
        }
    }

    private fun configureLocalHumanVoice(engine: TextToSpeech) {
        val speechAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        engine.setAudioAttributes(speechAttrs)

        val frResult = engine.setLanguage(Locale.FRENCH)
        if (frResult == TextToSpeech.LANG_MISSING_DATA || frResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            val caResult = engine.setLanguage(Locale.CANADA_FRENCH)
            if (caResult == TextToSpeech.LANG_MISSING_DATA || caResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w(TAG, "French TTS language unavailable, using default locale.")
            }
        }

        val bestVoice = selectBestFrenchVoice(engine)
        if (bestVoice != null) {
            engine.voice = bestVoice
            Log.d(TAG, "Selected human French TTS voice: ${bestVoice.name}, quality=${bestVoice.quality}")
        }

        // Conversational Grade-1 teacher pacing and warm pitch
        engine.setSpeechRate(0.96f)
        engine.setPitch(1.02f)

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
                abandonAudioFocus()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
                abandonAudioFocus()
            }
        })
    }

    private fun selectBestFrenchVoice(engine: TextToSpeech): Voice? {
        val voices = try {
            engine.voices.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }
        return voices
            .filter { voice ->
                voice.locale.language.equals("fr", ignoreCase = true) &&
                    !voice.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
            }
            .maxByOrNull { voice ->
                var score = 0
                if (voice.locale.country.equals("FR", ignoreCase = true)) score += 60
                score += when (voice.quality) {
                    Voice.QUALITY_VERY_HIGH -> 140
                    Voice.QUALITY_HIGH -> 90
                    Voice.QUALITY_NORMAL -> 30
                    else -> 0
                }
                val lowerName = voice.name.lowercase(Locale.ROOT)
                if ("neural" in lowerName || "natural" in lowerName || "wavenet" in lowerName) score += 55
                if (!voice.isNetworkConnectionRequired) score += 15
                score
            }
    }

    fun boostVolumeNow() {
        _loudModeEnabled.value = true
        soundEffects.boostMediaVolumeIfQuiet()
    }

    fun speakCountingStep(step: Int) {
        soundEffects.playCountNote(step)
        speakLocalOnly(FrenchSpokenParser.numberToFrenchWord(step), interrupt = true)
    }

    fun speak(text: String, interrupt: Boolean = true, preferHumanAiVoice: Boolean = true) {
        val naturalText = formatForHumanFrenchSpeech(text)
        if (naturalText.isBlank()) return

        if (interrupt) {
            stopSpeaking()
        }

        if (!preferHumanAiVoice) {
            speakLocalOnly(naturalText, interrupt)
            return
        }

        activeSpeechJob = scope.launch {
            requestAudioFocus()
            var handledByCloud = false
            try {
                handledByCloud = geminiSynthesizer.speakNaturally(
                    spokenText = naturalText,
                    onPlaybackStarted = { _isSpeaking.value = true },
                    onPlaybackEnded = {
                        _isSpeaking.value = false
                        abandonAudioFocus()
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Human AI voice fallback triggered: ${e.message}")
            }

            if (!handledByCloud) {
                speakLocalOnly(naturalText, interrupt = true)
            }
        }
    }

    private fun speakLocalOnly(naturalText: String, interrupt: Boolean) {
        if (!ttsReady || naturalText.isBlank()) {
            abandonAudioFocus()
            return
        }
        requestAudioFocus()
        val queueMode = if (interrupt) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val utteranceId = "maths1re_${System.currentTimeMillis()}"
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
        }
        tts?.speak(naturalText, queueMode, params, utteranceId)
    }

    fun stopSpeaking() {
        activeSpeechJob?.cancel()
        activeSpeechJob = null
        geminiSynthesizer.stopPlayback()
        tts?.stop()
        _isSpeaking.value = false
        abandonAudioFocus()
    }

    fun clearError() {
        _voiceStatusError.value = null
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(appContext)
    }

    fun startListening(onResult: (String) -> Unit) {
        _voiceStatusError.value = null
        if (!isSpeechRecognitionAvailable()) {
            _voiceStatusError.value = "La reconnaissance vocale n'est pas disponible sur cet appareil."
            return
        }
        stopSpeaking()
        soundEffects.playMicStart()
        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    _isListening.value = false
                    soundEffects.playMicStop()
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Je n'ai pas bien entendu. Réessaie en parlant doucement !"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Aucun son détecté. Appuie sur le micro pour parler."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Autorise le microphone pour utiliser l'aide vocale."
                        else -> "Micro indisponible pour le moment (code $error)."
                    }
                    _voiceStatusError.value = msg
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull()?.trim()
                    if (!spoken.isNullOrBlank()) {
                        _lastRecognizedText.value = spoken
                        onResult(spoken)
                    } else {
                        _voiceStatusError.value = "Je n'ai pas compris. Réessaie !"
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            _isListening.value = true
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "SpeechRecognizer start failed", e)
            _isListening.value = false
            _voiceStatusError.value = "Impossible de démarrer le micro."
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        if (_isListening.value) {
            soundEffects.playMicStop()
        }
        _isListening.value = false
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            activeSpeechJob?.cancel()
            geminiSynthesizer.stopPlayback()
            soundEffects.release()
            tts?.stop()
            tts?.shutdown()
            speechRecognizer?.destroy()
            abandonAudioFocus()
            scope.cancel()
        } catch (_: Exception) {
        }
    }

    private fun formatForHumanFrenchSpeech(raw: String): String {
        return raw
            .replace("«", "")
            .replace("»", "")
            .replace("+", " plus ")
            .replace("−", " moins ")
            .replace("=", " égale ")
            .replace("1er", "premier")
            .replace("2ème", "deuxième")
            .replace("3ème", "troisième")
            .replace("4ème", "quatrième")
            .replace("5ème", "cinquième")
            .replace(Regex("\\(\\s*\\?\\s*\\)"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}

object FrenchSpokenParser {
    private val frenchWordsToInt = mapOf(
        "zéro" to 0, "zero" to 0,
        "un" to 1, "une" to 1,
        "deux" to 2,
        "trois" to 3,
        "quatre" to 4,
        "cinq" to 5,
        "six" to 6,
        "sept" to 7,
        "huit" to 8,
        "neuf" to 9,
        "dix" to 10,
        "onze" to 11,
        "douze" to 12,
        "treize" to 13,
        "quatorze" to 14,
        "quinze" to 15,
        "seize" to 16,
        "dix-sept" to 17, "dix sept" to 17,
        "dix-huit" to 18, "dix huit" to 18,
        "dix-neuf" to 19, "dix neuf" to 19,
        "vingt" to 20,
        "vingt et un" to 21, "vingt-et-un" to 21,
        "vingt-deux" to 22, "vingt deux" to 22,
        "vingt-trois" to 23, "vingt trois" to 23,
        "vingt-quatre" to 24, "vingt quatre" to 24,
        "vingt-cinq" to 25, "vingt cinq" to 25,
        "vingt-six" to 26, "vingt six" to 26,
        "vingt-sept" to 27, "vingt sept" to 27,
        "vingt-huit" to 28, "vingt huit" to 28,
        "vingt-neuf" to 29, "vingt neuf" to 29,
        "trente" to 30,
        "trente et un" to 31, "trente-et-un" to 31,
        "trente-deux" to 32, "trente deux" to 32,
        "trente-trois" to 33, "trente trois" to 33,
        "trente-quatre" to 34, "trente quatre" to 34,
        "trente-cinq" to 35, "trente cinq" to 35,
        "trente-six" to 36, "trente six" to 36,
        "trente-sept" to 37, "trente sept" to 37,
        "trente-huit" to 38, "trente huit" to 38,
        "trente-neuf" to 39, "trente neuf" to 39,
        "quarante" to 40
    )

    fun extractNumber(spoken: String): Int? {
        val clean = spoken.lowercase(Locale.FRENCH).trim()
        val digitMatch = Regex("\\b(\\d{1,2})\\b").find(clean)
        if (digitMatch != null) {
            return digitMatch.groupValues[1].toIntOrNull()
        }
        val sortedKeys = frenchWordsToInt.keys.sortedByDescending { it.length }
        for (word in sortedKeys) {
            if (clean.contains(word)) {
                return frenchWordsToInt[word]
            }
        }
        return null
    }

    fun isAskingForHelp(spoken: String): Boolean {
        val clean = spoken.lowercase(Locale.FRENCH)
        return listOf("aide", "indice", "comprends pas", "comment", "pourquoi", "explique", "génie", "genie")
            .any { clean.contains(it) }
    }

    fun matchesOption(spoken: String, optionLabel: String): Boolean {
        val spokenClean = spoken.lowercase(Locale.FRENCH).trim()
        val optionClean = optionLabel.lowercase(Locale.FRENCH).trim()
        if (spokenClean == optionClean || spokenClean.contains(optionClean)) return true
        val spokenNum = extractNumber(spokenClean)
        val optionNum = extractNumber(optionClean)
        if (spokenNum != null && optionNum != null && spokenNum == optionNum) {
            val spokenHalf = spokenClean.contains("demi") || spokenClean.contains("30")
            val optionHalf = optionClean.contains("demi") || optionClean.contains("30")
            if (optionClean.contains("heure") || spokenClean.contains("heure")) {
                return spokenHalf == optionHalf
            }
            return true
        }
        return false
    }

    fun numberToFrenchWord(n: Int): String = when (n) {
        0 -> "zéro"
        1 -> "un"
        2 -> "deux"
        3 -> "trois"
        4 -> "quatre"
        5 -> "cinq"
        6 -> "six"
        7 -> "sept"
        8 -> "huit"
        9 -> "neuf"
        10 -> "dix"
        11 -> "onze"
        12 -> "douze"
        else -> n.toString()
    }
}
