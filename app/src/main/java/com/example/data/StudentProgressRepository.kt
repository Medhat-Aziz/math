package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max
import kotlin.math.min

class StudentProgressRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("L'élève doit être connecté avec Google.")
    }

    fun observeProfile(userId: String): Flow<StudentProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Utilisateur incohérent." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StudentProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                }
        )
    }

    fun observeChapterProgress(userId: String): Flow<List<ChapterProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Utilisateur incohérent." }
        val path = "users/$uid/chapter_progress"
        emitAll(
            db.collection("users").document(uid).collection("chapter_progress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChapterProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeRecentAttempts(userId: String): Flow<List<ExerciseAttempt>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Utilisateur incohérent." }
        val path = "users/$uid/exercise_attempts"
        emitAll(
            db.collection("users").document(uid).collection("exercise_attempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ExerciseAttempt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    suspend fun ensureProfileExists(displayName: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifBlank { "Élève" }.take(60)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "totalStars" to 0L,
                    "totalExercisesCompleted" to 0L,
                    "totalCorrectAnswers" to 0L,
                    "currentStreak" to 0L,
                    "bestStreak" to 0L,
                    "voiceReadAloudEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateVoicePreference(enabled: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "voiceReadAloudEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordExerciseAttempt(
        chapterId: String,
        lessonId: String,
        exerciseType: String,
        promptText: String,
        correct: Boolean,
        usedVoiceHelp: Boolean,
        starsAwarded: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/exercise_attempts"
        return try {
            val uid = requireUserId()
            val safeChapterId = chapterId.take(20).ifBlank { "ch_1" }
            val safeLessonId = lessonId.take(20).ifBlank { "1-1" }
            val safeType = exerciseType.take(40).ifBlank { "MATH" }
            val safePrompt = promptText.trim().take(200).ifBlank { "Exercice" }
            val safeStars = starsAwarded.coerceIn(0L, 3L)

            val attemptRef = db.collection("users").document(uid)
                .collection("exercise_attempts").document()
            docPath = attemptRef.path

            val attemptPayload = mapOf(
                "userId" to uid,
                "chapterId" to safeChapterId,
                "lessonId" to safeLessonId,
                "exerciseType" to safeType,
                "promptText" to safePrompt,
                "correct" to correct,
                "usedVoiceHelp" to usedVoiceHelp,
                "starsAwarded" to safeStars,
                "createdAt" to FieldValue.serverTimestamp()
            )
            attemptRef.set(attemptPayload).await()

            // Update profile summary counters
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val profileSnap = userRef.get().await()
            if (profileSnap.exists()) {
                val prevStars = profileSnap.getLong("totalStars") ?: 0L
                val prevTotal = profileSnap.getLong("totalExercisesCompleted") ?: 0L
                val prevCorrect = profileSnap.getLong("totalCorrectAnswers") ?: 0L
                val prevStreak = profileSnap.getLong("currentStreak") ?: 0L
                val prevBest = profileSnap.getLong("bestStreak") ?: 0L
                val newStreak = if (correct) prevStreak + 1L else 0L
                val newBest = max(prevBest, newStreak)

                userRef.update(
                    mapOf(
                        "totalStars" to min(100000L, prevStars + safeStars),
                        "totalExercisesCompleted" to min(1000000L, prevTotal + 1L),
                        "totalCorrectAnswers" to min(1000000L, prevCorrect + if (correct) 1L else 0L),
                        "currentStreak" to min(100000L, newStreak),
                        "bestStreak" to min(100000L, newBest),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordChapterSessionResult(
        chapterId: String,
        chapterNumber: Int,
        totalLessons: Int,
        sessionCorrect: Int,
        sessionTotal: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chapter_progress/$chapterId"
        return try {
            val uid = requireUserId()
            require(chapterId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "ID chapitre invalide" }
            val safeChapterNum = chapterNumber.coerceIn(1, 9).toLong()
            val safeTotalLessons = totalLessons.coerceIn(1, 50).toLong()
            val safeTotal = max(1, sessionTotal)
            val percent = ((sessionCorrect.toDouble() / safeTotal.toDouble()) * 100.0)
                .toLong().coerceIn(0L, 100L)
            val sessionStars = when {
                percent >= 85L -> 3L
                percent >= 60L -> 2L
                percent > 0L -> 1L
                else -> 0L
            }

            val chRef = db.collection("users").document(uid)
                .collection("chapter_progress").document(chapterId)
            docPath = chRef.path

            val snap = chRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "chapterId" to chapterId,
                    "chapterNumber" to safeChapterNum,
                    "starsEarned" to sessionStars,
                    "lessonsCompleted" to if (sessionCorrect > 0) 1L else 0L,
                    "totalLessons" to safeTotalLessons,
                    "correctCount" to sessionCorrect.toLong().coerceAtLeast(0L),
                    "attemptCount" to safeTotal.toLong(),
                    "bestScorePercent" to percent,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                chRef.set(payload).await()
            } else {
                val prevStars = snap.getLong("starsEarned") ?: 0L
                val prevLessons = snap.getLong("lessonsCompleted") ?: 0L
                val prevCorrect = snap.getLong("correctCount") ?: 0L
                val prevAttempts = snap.getLong("attemptCount") ?: 0L
                val prevBest = snap.getLong("bestScorePercent") ?: 0L

                val updatedLessons = if (percent >= 60L) {
                    min(safeTotalLessons, prevLessons + 1L)
                } else {
                    prevLessons
                }

                chRef.update(
                    mapOf(
                        "starsEarned" to max(prevStars, sessionStars).coerceIn(0L, 3L),
                        "lessonsCompleted" to updatedLessons,
                        "totalLessons" to safeTotalLessons,
                        "correctCount" to min(100000L, prevCorrect + sessionCorrect.toLong()),
                        "attemptCount" to min(100000L, prevAttempts + safeTotal.toLong()),
                        "bestScorePercent" to max(prevBest, percent).coerceIn(0L, 100L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
