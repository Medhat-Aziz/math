package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.ExerciseFormat
import com.example.domain.MathExercise
import com.example.ui.components.ExerciseVisualStage
import com.example.ui.components.MascotBadge
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralLight
import com.example.ui.theme.CoralRed
import com.example.ui.theme.MintGreen
import com.example.ui.theme.MintLight
import com.example.ui.theme.SkySoft
import com.example.ui.theme.SunshineDeep
import com.example.ui.theme.SunshineGold
import com.example.ui.theme.SunshineLight
import com.example.viewmodel.ExerciseSessionState
import com.example.viewmodel.TutorUiState
import com.example.voice.FrenchSpokenParser
import com.example.voice.FrenchVoiceAssistant

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseSessionScreen(
    sessionState: ExerciseSessionState,
    tutorState: TutorUiState,
    voiceReadAloudEnabled: Boolean,
    voiceAssistant: FrenchVoiceAssistant,
    onToggleTenFrameCell: (Int) -> Unit,
    onSelectPositionIndex: (Int) -> Unit,
    onSubmitChoice: (String) -> Unit,
    onSkipExercise: () -> Unit,
    onNextExercise: () -> Unit,
    onAskGenieHint: () -> Unit,
    onSpokenInput: (String) -> Unit,
    onReplaySession: () -> Unit,
    onExitSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isListening by voiceAssistant.isListening.collectAsStateWithLifecycle()
    val lastSpoken by voiceAssistant.lastRecognizedText.collectAsStateWithLifecycle()
    val voiceError by voiceAssistant.voiceStatusError.collectAsStateWithLifecycle()
    var permissionDeniedMsg by remember { mutableStateOf<String?>(null) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedMsg = null
            voiceAssistant.startListening(onSpokenInput)
        } else {
            permissionDeniedMsg = "Autorise le microphone pour répondre ou demander de l'aide à la voix."
        }
    }

    BackHandler {
        voiceAssistant.stopSpeaking()
        voiceAssistant.stopListening()
        onExitSession()
    }

    val currentExercise = sessionState.currentExercise
    LaunchedEffect(currentExercise?.id, sessionState.sessionFinished, voiceReadAloudEnabled) {
        if (!sessionState.sessionFinished && currentExercise != null && voiceReadAloudEnabled) {
            voiceAssistant.speak(currentExercise.spokenPromptFr)
        }
    }

    LaunchedEffect(sessionState.answerFeedback) {
        val feedback = sessionState.answerFeedback ?: return@LaunchedEffect
        if (feedback.isCorrect) {
            voiceAssistant.soundEffects.playSuccessFanfare()
        } else {
            voiceAssistant.soundEffects.playTryAgain()
        }
    }

    LaunchedEffect(sessionState.sessionFinished) {
        if (sessionState.sessionFinished) {
            voiceAssistant.soundEffects.playCelebration()
            if (voiceReadAloudEnabled) {
                voiceAssistant.speak(
                    "Bravo ! Tu as terminé la série et gagné ${sessionState.sessionStarsEarned} étoiles !"
                )
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Chapitre ${sessionState.chapter.number}",
                            style = MaterialTheme.typography.labelLarge,
                            color = sessionState.chapter.accentColor
                        )
                        Text(
                            text = sessionState.chapter.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            voiceAssistant.stopSpeaking()
                            voiceAssistant.stopListening()
                            onExitSession()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("back_to_chapters_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Retour aux chapitres"
                        )
                    }
                },
                actions = {
                    if (currentExercise != null && !sessionState.sessionFinished) {
                        IconButton(
                            onClick = {
                                voiceAssistant.boostVolumeNow()
                                voiceAssistant.speak(currentExercise.spokenPromptFr)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("read_question_aloud_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Écouter la question",
                                tint = CobaltPrimary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (sessionState.sessionFinished) {
                SessionSummaryView(
                    sessionState = sessionState,
                    onReplaySession = onReplaySession,
                    onExitSession = onExitSession
                )
            } else if (currentExercise != null) {
                val total = sessionState.exercises.size.coerceAtLeast(1)
                val progress = (sessionState.currentIndex + 1).toFloat() / total.toFloat()

                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Progress bar row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { progress },
                            color = sessionState.chapter.accentColor,
                            trackColor = SkySoft,
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                        )
                        Text(
                            text = "${sessionState.currentIndex + 1} / $total",
                            style = MaterialTheme.typography.titleMedium,
                            color = CobaltPrimary
                        )
                    }

                    // Question prompt card with mascot & speaker button
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = SkySoft,
                        border = BorderStroke(1.5.dp, CobaltPrimary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MascotBadge(
                                mascotName = sessionState.chapter.mascotName,
                                size = 48.dp
                            )
                            Text(
                                text = currentExercise.questionFr,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    voiceAssistant.boostVolumeNow()
                                    voiceAssistant.speak(currentExercise.spokenPromptFr)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Relire l'énoncé",
                                    tint = CobaltPrimary
                                )
                            }
                        }
                    }

                    // Interactive visual stage
                    ExerciseVisualStage(
                        exercise = currentExercise,
                        tenFrameFilled = sessionState.tenFrameFilled,
                        onToggleTenFrameCell = { idx ->
                            val willAdd = idx !in sessionState.tenFrameFilled
                            val nextSize = if (willAdd) sessionState.tenFrameFilled.size + 1 else sessionState.tenFrameFilled.size
                            if (willAdd) {
                                voiceAssistant.soundEffects.playCountNote(nextSize)
                            } else {
                                voiceAssistant.soundEffects.playTap()
                            }
                            onToggleTenFrameCell(idx)
                        },
                        selectedPositionIndex = sessionState.selectedPositionIndex,
                        onSelectPositionIndex = onSelectPositionIndex,
                        onCountItemTapped = { num ->
                            voiceAssistant.speakCountingStep(num)
                        }
                    )

                    // Answer controls
                    AnswerControlsSection(
                        exercise = currentExercise,
                        sessionState = sessionState,
                        onSubmitChoice = onSubmitChoice
                    )

                    // Voice-assisted problem solving bar
                    VoiceAssistantControlsRow(
                        isListening = isListening,
                        isTutorLoading = tutorState is TutorUiState.Loading || tutorState is TutorUiState.Streaming,
                        onMicClicked = {
                            if (isListening) {
                                voiceAssistant.stopListening()
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    permissionDeniedMsg = null
                                    voiceAssistant.startListening(onSpokenInput)
                                } else {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        onGenieHintClicked = onAskGenieHint
                    )

                    if (!lastSpoken.isNullOrBlank()) {
                        Text(
                            text = "Tu as dit : « $lastSpoken »",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    val activeVoiceError = permissionDeniedMsg ?: voiceError
                    if (activeVoiceError != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SunshineLight),
                            border = BorderStroke(1.dp, SunshineGold),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = activeVoiceError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SunshineDeep,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Génie AI Tutor bubble
                    TutorFeedbackBubble(
                        tutorState = tutorState,
                        onSpeakText = { text -> voiceAssistant.speak(text) }
                    )

                    // Answer feedback + next action
                    AnimatedVisibility(visible = sessionState.answerFeedback != null) {
                        sessionState.answerFeedback?.let { feedback ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (feedback.isCorrect) MintLight else CoralLight
                                ),
                                border = BorderStroke(
                                    1.5.dp,
                                    if (feedback.isCorrect) MintGreen else CoralRed
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (feedback.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = if (feedback.isCorrect) MintGreen else CoralRed
                                        )
                                        Text(
                                            text = feedback.message,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (!sessionState.currentResolved && sessionState.wrongAttemptCount >= 2) {
                                        Spacer(Modifier.height(10.dp))
                                        OutlinedButton(
                                            onClick = onSkipExercise,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("show_answer_skip_button")
                                        ) {
                                            Text("Voir la réponse et continuer")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (sessionState.currentResolved) {
                        Button(
                            onClick = onNextExercise,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MintGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("next_exercise_button")
                        ) {
                            Text(
                                text = if (sessionState.currentIndex + 1 >= total) {
                                    "Terminer la série"
                                } else {
                                    "Exercice suivant"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null
                            )
                        }
                    }

                    if (sessionState.syncError != null) {
                        Text(
                            text = sessionState.syncError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoralRed
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnswerControlsSection(
    exercise: MathExercise,
    sessionState: ExerciseSessionState,
    onSubmitChoice: (String) -> Unit
) {
    when (exercise.format) {
        ExerciseFormat.POSITION_TAP -> {
            Text(
                text = "Touche directement l'image ci-dessus !",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = CobaltPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        ExerciseFormat.TEN_FRAME_FILL -> {
            Button(
                onClick = { onSubmitChoice("valider") },
                enabled = !sessionState.currentResolved,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("verify_ten_frame_button")
            ) {
                Text(
                    text = "Vérifier (${sessionState.tenFrameFilled.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        else -> {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = if (exercise.choices.any { it.label.length > 10 }) 1 else 2
            ) {
                exercise.choices.forEach { choice ->
                    val isSelected = sessionState.selectedChoiceId == choice.id
                    val isCorrectChoice = choice.id == exercise.correctChoiceId
                    val containerColor = when {
                        sessionState.currentResolved && isCorrectChoice -> MintGreen
                        isSelected && sessionState.answerFeedback?.isCorrect == false -> CoralRed
                        isSelected -> CobaltPrimary
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val contentColor = when {
                        (sessionState.currentResolved && isCorrectChoice) || isSelected -> Color.White
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    Button(
                        onClick = { onSubmitChoice(choice.id) },
                        enabled = !sessionState.currentResolved,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = containerColor,
                            contentColor = contentColor,
                            disabledContainerColor = containerColor,
                            disabledContentColor = contentColor
                        ),
                        border = BorderStroke(
                            2.dp,
                            if (isSelected) containerColor else CobaltPrimary.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("choice_${choice.id}")
                    ) {
                        Text(
                            text = choice.label,
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceAssistantControlsRow(
    isListening: Boolean,
    isTutorLoading: Boolean,
    onMicClicked: () -> Unit,
    onGenieHintClicked: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onMicClicked,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isListening) CoralRed else Color(0xFF00897B),
                contentColor = Color.White
            ),
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .minimumInteractiveComponentSize()
                .testTag("voice_answer_button")
        ) {
            Icon(
                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = if (isListening) "Arrêter le micro" else "Parler au micro"
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isListening) "J'écoute..." else "Parler",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedButton(
            onClick = onGenieHintClicked,
            enabled = !isTutorLoading,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(2.dp, SunshineGold),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = SunshineLight,
                contentColor = SunshineDeep
            ),
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .minimumInteractiveComponentSize()
                .testTag("genie_hint_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "Demander un indice à Génie"
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Indice Génie",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TutorFeedbackBubble(
    tutorState: TutorUiState,
    onSpeakText: (String) -> Unit
) {
    if (tutorState is TutorUiState.Idle) return

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SunshineLight,
        border = BorderStroke(1.5.dp, SunshineGold),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("genie_tutor_bubble")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MascotBadge(mascotName = "Génie", size = 44.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Génie te conseille :",
                    style = MaterialTheme.typography.labelLarge,
                    color = SunshineDeep
                )
                Spacer(Modifier.height(4.dp))
                when (tutorState) {
                    is TutorUiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Génie réfléchit...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    is TutorUiState.Streaming -> {
                        Text(tutorState.text, style = MaterialTheme.typography.bodyLarge)
                    }
                    is TutorUiState.Success -> {
                        Text(tutorState.text, style = MaterialTheme.typography.bodyLarge)
                    }
                    is TutorUiState.Error -> {
                        Text(tutorState.message, style = MaterialTheme.typography.bodyMedium, color = CoralRed)
                    }
                    is TutorUiState.Idle -> Unit
                }
            }
            if (tutorState is TutorUiState.Success) {
                IconButton(
                    onClick = { onSpeakText(tutorState.text) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Écouter le conseil de Génie",
                        tint = SunshineDeep
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionSummaryView(
    sessionState: ExerciseSessionState,
    onReplaySession: () -> Unit,
    onExitSession: () -> Unit
) {
    val total = sessionState.exercises.size.coerceAtLeast(1)
    Column(
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, SunshineGold),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .background(SunshineLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    MascotBadge(mascotName = sessionState.chapter.mascotName, size = 64.dp)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Bravo ! Série terminée !",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CobaltPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Chapitre ${sessionState.chapter.number} : ${sessionState.chapter.title}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = SunshineGold)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "+${sessionState.sessionStarsEarned}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = SunshineDeep
                            )
                        }
                        Text("Étoiles gagnées", style = MaterialTheme.typography.labelLarge)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${sessionState.sessionCorrectFirstTry}/$total",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MintGreen
                        )
                        Text("Du 1er coup", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onReplaySession,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .minimumInteractiveComponentSize()
                .testTag("replay_chapter_button")
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Rejouer ce chapitre", style = MaterialTheme.typography.titleMedium)
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = onExitSession,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .minimumInteractiveComponentSize()
                .testTag("finish_to_chapters_button")
        ) {
            Text("Retour aux chapitres", style = MaterialTheme.typography.titleMedium)
        }
    }
}
