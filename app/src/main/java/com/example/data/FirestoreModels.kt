package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Élève",
    val totalStars: Long = 0L,
    val totalExercisesCompleted: Long = 0L,
    val totalCorrectAnswers: Long = 0L,
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    val voiceReadAloudEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChapterProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chapterId: String = "",
    val chapterNumber: Long = 1L,
    val starsEarned: Long = 0L,
    val lessonsCompleted: Long = 0L,
    val totalLessons: Long = 1L,
    val correctCount: Long = 0L,
    val attemptCount: Long = 0L,
    val bestScorePercent: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExerciseAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chapterId: String = "",
    val lessonId: String = "",
    val exerciseType: String = "",
    val promptText: String = "",
    val correct: Boolean = false,
    val usedVoiceHelp: Boolean = false,
    val starsAwarded: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)
