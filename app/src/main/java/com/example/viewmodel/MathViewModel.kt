package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GenieAiTutor
import com.example.ai.TutorStreamEvent
import com.example.data.ChapterProgress
import com.example.data.ExerciseAttempt
import com.example.data.StudentProfile
import com.example.data.StudentProgressRepository
import com.example.domain.ChapterInfo
import com.example.domain.CurriculumCatalog
import com.example.domain.ExerciseFormat
import com.example.domain.ExerciseGenerator
import com.example.domain.MathExercise
import com.example.voice.FrenchSpokenParser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface TutorUiState {
    data object Idle : TutorUiState
    data object Loading : TutorUiState
    data class Streaming(val text: String) : TutorUiState
    data class Success(val text: String) : TutorUiState
    data class Error(val message: String) : TutorUiState
}

data class AnswerFeedback(
    val isCorrect: Boolean,
    val message: String,
    val starsAwarded: Long = 0L
)

data class ExerciseSessionState(
    val chapter: ChapterInfo = CurriculumCatalog.chapters.first(),
    val exercises: List<MathExercise> = emptyList(),
    val currentIndex: Int = 0,
    val selectedChoiceId: String? = null,
    val tenFrameFilled: Set<Int> = emptySet(),
    val selectedPositionIndex: Int? = null,
    val wrongAttemptCount: Int = 0,
    val usedVoiceHelpOnCurrent: Boolean = false,
    val currentResolved: Boolean = false,
    val answerFeedback: AnswerFeedback? = null,
    val sessionCorrectFirstTry: Int = 0,
    val sessionStarsEarned: Long = 0L,
    val sessionFinished: Boolean = false,
    val syncError: String? = null
) {
    val currentExercise: MathExercise?
        get() = exercises.getOrNull(currentIndex)
}

class MathViewModel(
    private val repository: StudentProgressRepository,
    private val genieTutor: GenieAiTutor,
    private val currentUserId: String,
    initialDisplayName: String
) : ViewModel() {

    val profileState: StateFlow<UiState<StudentProfile?>> =
        repository.observeProfile(currentUserId)
            .map<StudentProfile?, UiState<StudentProfile?>> { UiState.Success(it) }
            .onStart { emit(UiState.Loading) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(
                    UiState.Error(
                        firestoreError?.localizedMessage
                            ?: error.localizedMessage
                            ?: "Impossible de charger ton profil."
                    )
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = UiState.Loading
            )

    val chapterProgressState: StateFlow<UiState<List<ChapterProgress>>> =
        repository.observeChapterProgress(currentUserId)
            .map<List<ChapterProgress>, UiState<List<ChapterProgress>>> { UiState.Success(it) }
            .onStart { emit(UiState.Loading) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(
                    UiState.Error(
                        firestoreError?.localizedMessage
                            ?: error.localizedMessage
                            ?: "Impossible de charger la progression des chapitres."
                    )
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = UiState.Loading
            )

    val recentAttemptsState: StateFlow<UiState<List<ExerciseAttempt>>> =
        repository.observeRecentAttempts(currentUserId)
            .map<List<ExerciseAttempt>, UiState<List<ExerciseAttempt>>> { UiState.Success(it) }
            .onStart { emit(UiState.Loading) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(
                    UiState.Error(
                        firestoreError?.localizedMessage
                            ?: error.localizedMessage
                            ?: "Impossible de charger l'historique des exercices."
                    )
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = UiState.Loading
            )

    private val _sessionState = MutableStateFlow(ExerciseSessionState())
    val sessionState: StateFlow<ExerciseSessionState> = _sessionState.asStateFlow()

    private val _tutorState = MutableStateFlow<TutorUiState>(TutorUiState.Idle)
    val tutorState: StateFlow<TutorUiState> = _tutorState.asStateFlow()

    private val _profileSyncError = MutableStateFlow<String?>(null)
    val profileSyncError: StateFlow<String?> = _profileSyncError.asStateFlow()

    private var tutorJob: Job? = null

    init {
        viewModelScope.launch {
            val result = repository.ensureProfileExists(initialDisplayName)
            result.onFailure { err ->
                _profileSyncError.value = err.localizedMessage
                    ?: "Erreur lors de l'initialisation du profil."
            }
        }
    }

    fun clearProfileSyncError() {
        _profileSyncError.value = null
    }

    fun toggleVoiceReadAloud(enabled: Boolean) {
        viewModelScope.launch {
            val result = repository.updateVoicePreference(enabled)
            result.onFailure { err ->
                _profileSyncError.value = err.localizedMessage
                    ?: "Impossible de sauvegarder la préférence vocale."
            }
        }
    }

    fun startChapterSession(chapterId: String) {
        tutorJob?.cancel()
        _tutorState.value = TutorUiState.Idle
        val chapter = CurriculumCatalog.getChapter(chapterId)
        val generated = ExerciseGenerator.generateSession(chapter.id, count = 5)
        _sessionState.value = ExerciseSessionState(
            chapter = chapter,
            exercises = generated,
            currentIndex = 0
        )
    }

    fun toggleTenFrameCell(cellIndex: Int) {
        val state = _sessionState.value
        if (state.currentResolved) return
        _sessionState.update { current ->
            val nextSet = if (cellIndex in current.tenFrameFilled) {
                current.tenFrameFilled - cellIndex
            } else {
                current.tenFrameFilled + cellIndex
            }
            current.copy(tenFrameFilled = nextSet, answerFeedback = null)
        }
    }

    fun selectPositionAndCheck(index: Int, onSpokenFeedback: (String) -> Unit) {
        val state = _sessionState.value
        if (state.currentResolved) return
        _sessionState.update { it.copy(selectedPositionIndex = index) }
        submitChoice("pos_$index", onSpokenFeedback)
    }

    fun submitTenFrame(onSpokenFeedback: (String) -> Unit) {
        val state = _sessionState.value
        val ex = state.currentExercise ?: return
        if (state.currentResolved) return
        val filledCount = state.tenFrameFilled.size
        val isCorrect = filledCount == ex.countA
        evaluateAnswer(
            selectedId = "tenframe_$filledCount",
            isCorrect = isCorrect,
            exercise = ex,
            onSpokenFeedback = onSpokenFeedback
        )
    }

    fun submitChoice(choiceId: String, onSpokenFeedback: (String) -> Unit) {
        val state = _sessionState.value
        val ex = state.currentExercise ?: return
        if (state.currentResolved) return
        if (ex.format == ExerciseFormat.TEN_FRAME_FILL) {
            submitTenFrame(onSpokenFeedback)
            return
        }
        val isCorrect = choiceId == ex.correctChoiceId
        evaluateAnswer(
            selectedId = choiceId,
            isCorrect = isCorrect,
            exercise = ex,
            onSpokenFeedback = onSpokenFeedback
        )
    }

    private fun evaluateAnswer(
        selectedId: String,
        isCorrect: Boolean,
        exercise: MathExercise,
        onSpokenFeedback: (String) -> Unit
    ) {
        val current = _sessionState.value
        if (isCorrect) {
            val firstTry = current.wrongAttemptCount == 0
            val stars = when {
                firstTry && !current.usedVoiceHelpOnCurrent -> 3L
                firstTry -> 2L
                else -> 1L
            }
            val praise = when (stars) {
                3L -> "Bravo ! C'est exactement ça !"
                2L -> "Super ! Tu as bien utilisé l'indice !"
                else -> "Bien joué, tu as persévéré !"
            }
            _sessionState.update {
                it.copy(
                    selectedChoiceId = selectedId,
                    currentResolved = true,
                    answerFeedback = AnswerFeedback(
                        isCorrect = true,
                        message = "$praise (${exercise.correctAnswerText})",
                        starsAwarded = stars
                    ),
                    sessionCorrectFirstTry = it.sessionCorrectFirstTry + if (firstTry) 1 else 0,
                    sessionStarsEarned = it.sessionStarsEarned + stars
                )
            }
            onSpokenFeedback(praise)

            viewModelScope.launch {
                val res = repository.recordExerciseAttempt(
                    chapterId = exercise.chapterId,
                    lessonId = exercise.lessonId,
                    exerciseType = exercise.format.name,
                    promptText = exercise.questionFr,
                    correct = firstTry,
                    usedVoiceHelp = current.usedVoiceHelpOnCurrent,
                    starsAwarded = stars
                )
                res.onFailure { err ->
                    _sessionState.update {
                        it.copy(syncError = err.localizedMessage ?: "Sauvegarde impossible.")
                    }
                }
            }
        } else {
            val nextWrong = current.wrongAttemptCount + 1
            val encouragement = if (nextWrong == 1) {
                "Presque ! Regarde bien les images et réessaie, ou demande de l'aide à Génie."
            } else {
                "Pas encore ! Appuie sur « Indice de Génie » pour trouver ensemble."
            }
            _sessionState.update {
                it.copy(
                    selectedChoiceId = selectedId,
                    wrongAttemptCount = nextWrong,
                    answerFeedback = AnswerFeedback(
                        isCorrect = false,
                        message = encouragement
                    )
                )
            }
            onSpokenFeedback(encouragement)
        }
    }

    fun skipOrContinueAfterDifficulty(onSpokenFeedback: (String) -> Unit) {
        val current = _sessionState.value
        val ex = current.currentExercise ?: return
        if (!current.currentResolved) {
            viewModelScope.launch {
                repository.recordExerciseAttempt(
                    chapterId = ex.chapterId,
                    lessonId = ex.lessonId,
                    exerciseType = ex.format.name,
                    promptText = ex.questionFr,
                    correct = false,
                    usedVoiceHelp = current.usedVoiceHelpOnCurrent,
                    starsAwarded = 0L
                ).onFailure { err ->
                    _sessionState.update {
                        it.copy(syncError = err.localizedMessage ?: "Sauvegarde impossible.")
                    }
                }
            }
            val msg = "La réponse était : ${ex.correctAnswerText}. Continuons !"
            _sessionState.update {
                it.copy(
                    currentResolved = true,
                    answerFeedback = AnswerFeedback(isCorrect = false, message = msg, starsAwarded = 0L)
                )
            }
            onSpokenFeedback(msg)
        }
    }

    fun advanceToNextExercise() {
        tutorJob?.cancel()
        _tutorState.value = TutorUiState.Idle
        val current = _sessionState.value
        val nextIndex = current.currentIndex + 1
        if (nextIndex >= current.exercises.size) {
            _sessionState.update { it.copy(sessionFinished = true) }
            viewModelScope.launch {
                val res = repository.recordChapterSessionResult(
                    chapterId = current.chapter.id,
                    chapterNumber = current.chapter.number,
                    totalLessons = current.chapter.totalLessons,
                    sessionCorrect = current.sessionCorrectFirstTry,
                    sessionTotal = current.exercises.size
                )
                res.onFailure { err ->
                    _sessionState.update {
                        it.copy(syncError = err.localizedMessage ?: "Erreur lors de la sauvegarde du chapitre.")
                    }
                }
            }
        } else {
            _sessionState.update {
                it.copy(
                    currentIndex = nextIndex,
                    selectedChoiceId = null,
                    tenFrameFilled = emptySet(),
                    selectedPositionIndex = null,
                    wrongAttemptCount = 0,
                    usedVoiceHelpOnCurrent = false,
                    currentResolved = false,
                    answerFeedback = null
                )
            }
        }
    }

    fun handleSpokenStudentInput(
        spokenText: String,
        onSpokenFeedback: (String) -> Unit,
        onSpeakTutorHint: (String) -> Unit
    ) {
        val current = _sessionState.value
        val ex = current.currentExercise ?: return
        _sessionState.update { it.copy(usedVoiceHelpOnCurrent = true) }

        // 1. If the child is asking for help / hint
        if (FrenchSpokenParser.isAskingForHelp(spokenText)) {
            askGenieForHint(spokenText, onSpeakTutorHint)
            return
        }

        // 2. For TEN_FRAME_FILL, fill spoken number and check
        if (ex.format == ExerciseFormat.TEN_FRAME_FILL) {
            val spokenNum = FrenchSpokenParser.extractNumber(spokenText)
            if (spokenNum != null && spokenNum in 0..10) {
                val cells = (0 until spokenNum).toSet()
                _sessionState.update { it.copy(tenFrameFilled = cells) }
                submitTenFrame(onSpokenFeedback)
                return
            }
        }

        // 3. Try matching a choice by text or French number word
        val matched = ex.choices.firstOrNull { choice ->
            FrenchSpokenParser.matchesOption(spokenText, choice.label)
        }
        if (matched != null) {
            if (ex.format == ExerciseFormat.POSITION_TAP) {
                val idx = matched.id.removePrefix("pos_").toIntOrNull()
                if (idx != null) {
                    selectPositionAndCheck(idx, onSpokenFeedback)
                    return
                }
            }
            submitChoice(matched.id, onSpokenFeedback)
            return
        }

        // 4. Fallback: ask Génie to interpret what the student said and give a gentle hint
        askGenieForHint(spokenText, onSpeakTutorHint)
    }

    fun askGenieForHint(
        spokenInput: String? = null,
        onSpeakFinalHint: (String) -> Unit
    ) {
        val current = _sessionState.value
        val ex = current.currentExercise ?: return
        _sessionState.update { it.copy(usedVoiceHelpOnCurrent = true) }

        tutorJob?.cancel()
        tutorJob = viewModelScope.launch {
            genieTutor.streamProblemHint(
                exerciseQuestion = ex.questionFr,
                studentSpokenInput = spokenInput,
                correctAnswerHint = ex.hintFr,
                wrongAttemptCount = current.wrongAttemptCount
            ).collect { event ->
                when (event) {
                    is TutorStreamEvent.Loading -> {
                        _tutorState.value = TutorUiState.Loading
                    }
                    is TutorStreamEvent.Streaming -> {
                        _tutorState.value = TutorUiState.Streaming(event.text)
                    }
                    is TutorStreamEvent.Success -> {
                        _tutorState.value = TutorUiState.Success(event.text)
                        onSpeakFinalHint(event.text)
                    }
                    is TutorStreamEvent.Error -> {
                        _tutorState.value = TutorUiState.Error(event.message)
                    }
                }
            }
        }
    }
}
