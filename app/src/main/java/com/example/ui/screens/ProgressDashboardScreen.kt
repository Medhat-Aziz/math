package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChapterProgress
import com.example.data.ExerciseAttempt
import com.example.data.StudentProfile
import com.example.domain.CurriculumCatalog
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
import com.example.viewmodel.UiState

@Composable
fun ProgressDashboardScreen(
    profileState: UiState<StudentProfile?>,
    chapterProgressState: UiState<List<ChapterProgress>>,
    recentAttemptsState: UiState<List<ExerciseAttempt>>,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data
    val chapterProgress = (chapterProgressState as? UiState.Success)?.data.orEmpty()
    val recentAttempts = (recentAttemptsState as? UiState.Success)?.data.orEmpty()
    val progressMap = chapterProgress.associateBy { it.chapterId }

    val totalDone = profile?.totalExercisesCompleted ?: 0L
    val totalCorrect = profile?.totalCorrectAnswers ?: 0L
    val accuracyPercent = if (totalDone > 0L) ((totalCorrect * 100L) / totalDone).toInt().coerceIn(0, 100) else 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("progress_dashboard_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Suivi visuel des progrès",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                MasteryGaugeCard(
                    accuracyPercent = accuracyPercent,
                    totalStars = profile?.totalStars ?: 0L,
                    bestStreak = profile?.bestStreak ?: 0L,
                    totalExercises = totalDone
                )
            }

            item {
                ChapterMasteryBarChart(progressMap = progressMap)
            }

            item {
                Text(
                    text = "Activité récente",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            when (recentAttemptsState) {
                is UiState.Loading -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Chargement des exercices récents...")
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CoralLight),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = recentAttemptsState.message,
                                color = Color(0xFF7F1D1D),
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    if (recentAttempts.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = SkySoft,
                                border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    MascotBadge(mascotName = "Doué", size = 46.dp)
                                    Text(
                                        text = "Fais ton premier exercice dans un chapitre pour voir tes progrès ici !",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = recentAttempts,
                            key = { it.id }
                        ) { attempt ->
                            RecentAttemptRow(attempt = attempt)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MasteryGaugeCard(
    accuracyPercent: Int,
    totalStars: Long,
    bestStreak: Long,
    totalExercises: Long
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier.size(106.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 14.dp.toPx()
                    drawArc(
                        color = SkySoft,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = MintGreen,
                        startAngle = -90f,
                        sweepAngle = (accuracyPercent / 100f) * 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$accuracyPercent%",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CobaltPrimary
                    )
                    Text(
                        text = "Réussite",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiLine(
                    icon = Icons.Rounded.Star,
                    tint = SunshineGold,
                    label = "Total d'étoiles",
                    value = "$totalStars"
                )
                KpiLine(
                    icon = Icons.Rounded.LocalFireDepartment,
                    tint = CoralRed,
                    label = "Meilleure série",
                    value = "$bestStreak"
                )
                KpiLine(
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    tint = CobaltPrimary,
                    label = "Exercices faits",
                    value = "$totalExercises"
                )
            }
        }
    }
}

@Composable
private fun KpiLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ChapterMasteryBarChart(
    progressMap: Map<String, ChapterProgress>
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Maîtrise par chapitre",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val chapters = CurriculumCatalog.chapters
                val colW = size.width / chapters.size
                val barW = colW * 0.56f
                val maxBarH = size.height - 24.dp.toPx()

                chapters.forEachIndexed { idx, ch ->
                    val score = (progressMap[ch.id]?.bestScorePercent ?: 0L).toFloat().coerceIn(0f, 100f)
                    val x = idx * colW + (colW - barW) / 2f

                    // Background track bar
                    drawRoundRect(
                        color = Color(0xFFF1F5F9),
                        topLeft = Offset(x, 4f),
                        size = Size(barW, maxBarH),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    // Filled score bar
                    val fillH = (score / 100f) * maxBarH
                    if (fillH > 0f) {
                        drawRoundRect(
                            color = ch.accentColor,
                            topLeft = Offset(x, 4f + (maxBarH - fillH)),
                            size = Size(barW, fillH),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CurriculumCatalog.chapters.forEach { ch ->
                    Text(
                        text = "Ch.${ch.number}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ch.accentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentAttemptRow(attempt: ExerciseAttempt) {
    val ch = CurriculumCatalog.getChapter(attempt.chapterId)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(if (attempt.correct) MintLight else SunshineLight, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = if (attempt.correct) "Réussi" else "À revoir",
                    tint = if (attempt.correct) MintGreen else SunshineDeep
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Chapitre ${ch.number} · Leçon ${attempt.lessonId}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ch.accentColor
                )
                Text(
                    text = attempt.promptText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = SunshineGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("${attempt.starsAwarded}", fontWeight = FontWeight.Bold, color = SunshineDeep)
                }
                if (attempt.usedVoiceHelp) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Aide vocale utilisée",
                        tint = CobaltPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
