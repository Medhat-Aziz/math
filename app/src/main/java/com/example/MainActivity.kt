package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.GenieAiTutor
import com.example.auth.signOut
import com.example.data.StudentProgressRepository
import com.example.firebase.configureAppCheck
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExerciseSessionScreen
import com.example.ui.screens.HomeChaptersScreen
import com.example.ui.screens.ProgressDashboardScreen
import com.example.ui.theme.Maths1reTheme
import com.example.viewmodel.MathViewModel
import com.example.viewmodel.UiState
import com.example.voice.FrenchVoiceAssistant
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow

private const val ROUTE_CHAPTERS = "chapters"
private const val ROUTE_PROGRESS = "progress"
private const val ROUTE_EXERCISE = "exercise/{chapterId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            Maths1reTheme {
                Maths1reApp()
            }
        }
    }
}

@Composable
private fun Maths1reApp() {
    val authFlow = remember {
        callbackFlow<FirebaseUser?> {
            val auth = Firebase.auth
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                trySend(firebaseAuth.currentUser)
            }
            auth.addAuthStateListener(listener)
            trySend(auth.currentUser)
            awaitClose { auth.removeAuthStateListener(listener) }
        }
    }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener updates currentUser */ })
    } else {
        val user = currentUser!!
        key(user.uid) {
            AuthenticatedAppShell(
                userId = user.uid,
                initialDisplayName = user.displayName ?: user.email?.substringBefore('@') ?: "Élève"
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    userId: String,
    initialDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val repository = remember(context) { StudentProgressRepository(context) }
    val genieTutor = remember { GenieAiTutor() }
    val voiceAssistant = remember(context) { FrenchVoiceAssistant(context) }

    DisposableEffect(voiceAssistant) {
        onDispose {
            voiceAssistant.release()
        }
    }

    val viewModel: MathViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                MathViewModel(
                    repository = repository,
                    genieTutor = genieTutor,
                    currentUserId = userId,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val chapterProgressState by viewModel.chapterProgressState.collectAsStateWithLifecycle()
    val recentAttemptsState by viewModel.recentAttemptsState.collectAsStateWithLifecycle()
    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val tutorState by viewModel.tutorState.collectAsStateWithLifecycle()
    val profileSyncError by viewModel.profileSyncError.collectAsStateWithLifecycle()

    val voiceReadAloudEnabled = (profileState as? UiState.Success)?.data?.voiceReadAloudEnabled ?: true
    voiceAssistant.soundEffects.enabled = voiceReadAloudEnabled

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_CHAPTERS
    val isInExercise = currentRoute.startsWith("exercise")

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail && !isInExercise) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_CHAPTERS,
                            onClick = {
                                navController.navigate(ROUTE_CHAPTERS) {
                                    popUpTo(ROUTE_CHAPTERS) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = "Exercices") },
                            label = { Text("Exercices") },
                            modifier = Modifier.testTag("nav_chapters")
                        )
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_PROGRESS,
                            onClick = {
                                navController.navigate(ROUTE_PROGRESS) {
                                    popUpTo(ROUTE_CHAPTERS)
                                    launchSingleTop = true
                                }
                            },
                            icon = { Icon(Icons.Rounded.BarChart, contentDescription = "Suivi visuel") },
                            label = { Text("Suivi visuel") },
                            modifier = Modifier.testTag("nav_progress")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !isInExercise) {
                    NavigationRail {
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_CHAPTERS,
                            onClick = {
                                navController.navigate(ROUTE_CHAPTERS) {
                                    popUpTo(ROUTE_CHAPTERS) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = "Exercices") },
                            label = { Text("Exercices") },
                            modifier = Modifier.testTag("rail_chapters")
                        )
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_PROGRESS,
                            onClick = {
                                navController.navigate(ROUTE_PROGRESS) {
                                    popUpTo(ROUTE_CHAPTERS)
                                    launchSingleTop = true
                                }
                            },
                            icon = { Icon(Icons.Rounded.BarChart, contentDescription = "Suivi visuel") },
                            label = { Text("Suivi visuel") },
                            modifier = Modifier.testTag("rail_progress")
                        )
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_CHAPTERS,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_CHAPTERS) {
                        HomeChaptersScreen(
                            profileState = profileState,
                            chapterProgressState = chapterProgressState,
                            syncError = profileSyncError,
                            onDismissSyncError = viewModel::clearProfileSyncError,
                            onToggleVoiceReadAloud = viewModel::toggleVoiceReadAloud,
                            onSelectChapter = { chapterId ->
                                voiceAssistant.soundEffects.playTap()
                                voiceAssistant.boostVolumeNow()
                                viewModel.startChapterSession(chapterId)
                                navController.navigate("exercise/$chapterId")
                            },
                            onSignOut = {
                                voiceAssistant.stopSpeaking()
                                voiceAssistant.stopListening()
                                signOut(credentialManager = credentialManager, scope = scope)
                            }
                        )
                    }

                    composable(ROUTE_PROGRESS) {
                        ProgressDashboardScreen(
                            profileState = profileState,
                            chapterProgressState = chapterProgressState,
                            recentAttemptsState = recentAttemptsState
                        )
                    }

                    composable(
                        route = ROUTE_EXERCISE,
                        arguments = listOf(navArgument("chapterId") { type = NavType.StringType })
                    ) { backStack ->
                        val chapterId = backStack.arguments?.getString("chapterId") ?: "ch_1"
                        ExerciseSessionScreen(
                            sessionState = sessionState,
                            tutorState = tutorState,
                            voiceReadAloudEnabled = voiceReadAloudEnabled,
                            voiceAssistant = voiceAssistant,
                            onToggleTenFrameCell = viewModel::toggleTenFrameCell,
                            onSelectPositionIndex = { idx ->
                                viewModel.selectPositionAndCheck(idx) { feedbackMsg ->
                                    if (voiceReadAloudEnabled) {
                                        voiceAssistant.speak(feedbackMsg)
                                    }
                                }
                            },
                            onSubmitChoice = { choiceId ->
                                viewModel.submitChoice(choiceId) { feedbackMsg ->
                                    if (voiceReadAloudEnabled) {
                                        voiceAssistant.speak(feedbackMsg)
                                    }
                                }
                            },
                            onSkipExercise = {
                                viewModel.skipOrContinueAfterDifficulty { msg ->
                                    if (voiceReadAloudEnabled) {
                                        voiceAssistant.speak(msg)
                                    }
                                }
                            },
                            onNextExercise = {
                                voiceAssistant.soundEffects.playTap()
                                viewModel.advanceToNextExercise()
                            },
                            onAskGenieHint = {
                                voiceAssistant.boostVolumeNow()
                                viewModel.askGenieForHint(null) { hintText ->
                                    voiceAssistant.speak(hintText)
                                }
                            },
                            onSpokenInput = { spoken ->
                                viewModel.handleSpokenStudentInput(
                                    spokenText = spoken,
                                    onSpokenFeedback = { feedbackMsg ->
                                        if (voiceReadAloudEnabled) {
                                            voiceAssistant.speak(feedbackMsg)
                                        }
                                    },
                                    onSpeakTutorHint = { hintText ->
                                        voiceAssistant.speak(hintText)
                                    }
                                )
                            },
                            onReplaySession = { viewModel.startChapterSession(chapterId) },
                            onExitSession = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
