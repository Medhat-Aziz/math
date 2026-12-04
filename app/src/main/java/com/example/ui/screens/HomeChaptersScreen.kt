package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChapterProgress
import com.example.data.StudentProfile
import com.example.domain.ChapterInfo
import com.example.domain.CurriculumCatalog
import com.example.ui.components.MascotBadge
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralLight
import com.example.ui.theme.CoralRed
import com.example.ui.theme.SkySoft
import com.example.ui.theme.SunshineDeep
import com.example.ui.theme.SunshineGold
import com.example.ui.theme.SunshineLight
import com.example.viewmodel.UiState

@Composable
fun HomeChaptersScreen(
    profileState: UiState<StudentProfile?>,
    chapterProgressState: UiState<List<ChapterProgress>>,
    syncError: String?,
    onDismissSyncError: () -> Unit,
    onToggleVoiceReadAloud: (Boolean) -> Unit,
    onSelectChapter: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data
    val progressList = (chapterProgressState as? UiState.Success)?.data.orEmpty()
    val progressMap = progressList.associateBy { it.chapterId }

    Box(
        modifier = modifier.fillMaxSize(),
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
                StudentHeaderCard(
                    profile = profile,
                    onToggleVoiceReadAloud = onToggleVoiceReadAloud,
                    onSignOut = onSignOut
                )
            }

            if (syncError != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CoralLight),
                        border = BorderStroke(1.dp, CoralRed),
                        shape = RoundedCornerShape(16.dp),
                        onClick = onDismissSyncError
                    ) {
                        Text(
                            text = "$syncError (Touche pour fermer)",
                            color = Color(0xFF7F1D1D),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            when (chapterProgressState) {
                is UiState.Loading -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Chargement de ta progression...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                                text = chapterProgressState.message,
                                color = Color(0xFF7F1D1D),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> Unit
            }

            item {
                Text(
                    text = "Choisis un chapitre pour t'entraîner",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(
                items = CurriculumCatalog.chapters,
                key = { it.id }
            ) { chapter ->
                ChapterCard(
                    chapter = chapter,
                    progress = progressMap[chapter.id],
                    onClick = { onSelectChapter(chapter.id) }
                )
            }
        }
    }
}

@Composable
private fun StudentHeaderCard(
    profile: StudentProfile?,
    onToggleVoiceReadAloud: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val displayName = profile?.displayName?.ifBlank { "Élève" } ?: "Élève"
    val voiceOn = profile?.voiceReadAloudEnabled ?: true

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CobaltPrimary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        MascotBadge(mascotName = "Génie", size = 40.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Bonjour, $displayName !",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "1ère primaire · Mathématiques",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onToggleVoiceReadAloud(!voiceOn) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_voice_read_aloud_button")
                    ) {
                        Icon(
                            imageVector = if (voiceOn) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = if (voiceOn) "Désactiver la lecture vocale" else "Activer la lecture vocale",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Se déconnecter",
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatChip(
                    icon = Icons.Rounded.Star,
                    iconTint = SunshineGold,
                    value = "${profile?.totalStars ?: 0}",
                    label = "Étoiles",
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    icon = Icons.Rounded.LocalFireDepartment,
                    iconTint = Color(0xFFFF7043),
                    value = "${profile?.currentStreak ?: 0}",
                    label = "Série",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.16f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(22.dp))
            Column {
                Text(text = value, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(text = label, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun ChapterCard(
    chapter: ChapterInfo,
    progress: ChapterProgress?,
    onClick: () -> Unit
) {
    val stars = (progress?.starsEarned ?: 0L).toInt().coerceIn(0, 3)
    val lessonsDone = (progress?.lessonsCompleted ?: 0L).toInt().coerceIn(0, chapter.totalLessons)
    val fraction = if (chapter.totalLessons > 0) lessonsDone.toFloat() / chapter.totalLessons.toFloat() else 0f

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, chapter.accentColor.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chapter_card_${chapter.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .background(chapter.accentColor.copy(alpha = 0.14f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                MascotBadge(mascotName = chapter.mascotName, size = 44.dp)
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = chapter.accentColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Chapitre ${chapter.number}",
                            style = MaterialTheme.typography.labelLarge,
                            color = chapter.accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (i in 1..3) {
                            Icon(
                                imageVector = if (i <= stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = null,
                                tint = if (i <= stars) SunshineGold else Color(0xFFCBD5E1),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = chapter.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = chapter.accentColor,
                        trackColor = SkySoft,
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = "$lessonsDone/${chapter.totalLessons}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SunshineDeep
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = chapter.accentColor,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Commencer ${chapter.title}",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
