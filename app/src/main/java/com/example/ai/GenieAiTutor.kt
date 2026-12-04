package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GenieAiTutor"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GenieAiTutor {

    private val systemPrompt = content {
        text(
            """
            Tu es Génie, un gentil coq professeur de mathématiques pour des élèves de 1ère primaire (6-7 ans) en français.
            Règles strictes :
            - Parle exactement comme un humain chaleureux, doux, expressif et très encourageant.
            - Maximum 2 ou 3 phrases courtes et naturelles, faciles à écouter à voix haute pour un enfant de 6 ans.
            - Guide l'élève étape par étape (par exemple en proposant de compter avec les doigts, de regarder les dessins, de garder 10 dans la tête, ou de lire la petite aiguille puis la grande aiguille) sans donner tout de suite la réponse finale sauf après une erreur.
            - Écris les mots de façon naturelle à l'oral, sans aucun astérisque, puce ni markdown.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun streamProblemHint(
        exerciseQuestion: String,
        studentSpokenInput: String?,
        correctAnswerHint: String,
        wrongAttemptCount: Int
    ): Flow<TutorStreamEvent> = flow {
        emit(TutorStreamEvent.Loading)
        val prompt = buildString {
            appendLine("Exercice de 1ère primaire : $exerciseQuestion")
            if (!studentSpokenInput.isNullOrBlank()) {
                appendLine("L'élève vient de dire : \"$studentSpokenInput\"")
            }
            if (wrongAttemptCount > 0) {
                appendLine("L'élève a déjà essayé $wrongAttemptCount fois.")
            }
            appendLine("Contexte pédagogique (ne le récite pas mot pour mot, utilise-le pour guider) : $correctAnswerHint")
            appendLine("Donne un conseil vocal court, doux et concret pour aider l'élève à trouver la solution.")
        }

        try {
            val fullText = runWithFallback { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(TutorStreamEvent.Streaming(accumulated.toString()))
                    }
                }
                accumulated.toString()
            }

            if (fullText.isNotBlank()) {
                emit(TutorStreamEvent.Success(fullText.trim()))
            } else {
                emit(TutorStreamEvent.Error("Génie n'a pas pu répondre. Réessaie dans un instant."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Tutor stream timed out", e)
            emit(TutorStreamEvent.Error("Génie met un peu trop de temps à réfléchir. Réessaie !"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Tutor stream failed", e)
            emit(TutorStreamEvent.Error(e.localizedMessage ?: "Erreur lors de l'aide vocale."))
        }
    }
}

sealed interface TutorStreamEvent {
    data object Loading : TutorStreamEvent
    data class Streaming(val text: String) : TutorStreamEvent
    data class Success(val text: String) : TutorStreamEvent
    data class Error(val message: String) : TutorStreamEvent
}
