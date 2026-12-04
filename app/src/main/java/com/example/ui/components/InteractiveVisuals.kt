package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ExerciseFormat
import com.example.domain.MathExercise
import com.example.domain.VisualKind
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralRed
import com.example.ui.theme.MintGreen
import com.example.ui.theme.SkySoft
import com.example.ui.theme.SunshineGold
import com.example.ui.theme.SunshineLight
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ExerciseVisualStage(
    exercise: MathExercise,
    tenFrameFilled: Set<Int>,
    onToggleTenFrameCell: (Int) -> Unit,
    selectedPositionIndex: Int?,
    onSelectPositionIndex: (Int) -> Unit,
    onCountItemTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            when (exercise.format) {
                ExerciseFormat.COUNT_AND_CHOOSE -> CountingScene(exercise, onCountItemTapped)
                ExerciseFormat.TEN_FRAME_FILL -> TenFrameInteractive(
                    filledIndices = tenFrameFilled,
                    onToggleCell = onToggleTenFrameCell
                )
                ExerciseFormat.NUMBER_BOND -> NumberBondVisual(exercise)
                ExerciseFormat.COMPARE_NUMBERS -> NumberStripVisual(exercise.countA, exercise.countB)
                ExerciseFormat.POSITION_TAP -> PositionTapVisual(
                    exercise = exercise,
                    selectedIndex = selectedPositionIndex,
                    onSelectIndex = onSelectPositionIndex
                )
                ExerciseFormat.ADDITION_STORY -> AdditionVisual(exercise)
                ExerciseFormat.SUBTRACTION_STORY -> SubtractionVisual(exercise)
                ExerciseFormat.DIFFERENCE_ROWS -> DifferenceRowsVisual(exercise)
                ExerciseFormat.LENGTH_ALIGNED -> AlignedLengthVisual(exercise)
                ExerciseFormat.LENGTH_GRID_BLOCKS -> GridBlocksLengthVisual(exercise)
                ExerciseFormat.PICTOGRAPH_READ -> PictographVisual(exercise)
                ExerciseFormat.TENS_ONES_BLOCKS -> TensOnesVisual(exercise)
                ExerciseFormat.NUMBER_LINE_HOP -> NumberLineHopVisual(exercise)
                ExerciseFormat.CLOCK_READ, ExerciseFormat.CLOCK_SET_HAND -> AnalogClockVisual(
                    hour = exercise.clockHour,
                    halfPast = exercise.clockHalfPast,
                    hideMinuteHand = exercise.format == ExerciseFormat.CLOCK_SET_HAND
                )
                ExerciseFormat.THREE_NUMBERS_STEP -> ThreeNumbersStepVisual(exercise)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CountingScene(
    exercise: MathExercise,
    onCountItemTapped: (Int) -> Unit
) {
    val tappedOrder = remember(exercise.id) { mutableStateListOf<Int>() }
    if (exercise.countA == 0) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(width = 180.dp, height = 76.dp)
                    .background(Color(0xFFF1F5F9), RoundedCornerShape(40.dp))
                    .border(2.dp, Color(0xFFCBD5E1), RoundedCornerShape(40.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Assiette vide",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Rien n'est là !",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 5
            ) {
                repeat(exercise.countA) { index ->
                    val tapNum = tappedOrder.indexOf(index).let { if (it >= 0) it + 1 else null }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (tapNum != null) SunshineLight else SkySoft)
                            .border(
                                2.dp,
                                if (tapNum != null) SunshineGold else Color.Transparent,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                if (!tappedOrder.contains(index)) {
                                    tappedOrder.add(index)
                                    onCountItemTapped(tappedOrder.size)
                                } else {
                                    onCountItemTapped(tappedOrder.indexOf(index) + 1)
                                }
                            }
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        VisualObjectIcon(kind = exercise.visualKind, size = 44.dp)
                        if (tapNum != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(20.dp)
                                    .background(CobaltPrimary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$tapNum",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Astuce : touche chaque dessin pour compter (${tappedOrder.size}/${exercise.countA})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TenFrameInteractive(
    filledIndices: Set<Int>,
    onToggleCell: (Int) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier
                .border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(14.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (row in 0..1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (col in 0..4) {
                        val idx = row * 5 + col
                        val filled = idx in filledIndices
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (filled) CoralRed else Color(0xFFF1F5F9))
                                .border(2.dp, if (filled) CoralRed else Color(0xFF94A3B8), CircleShape)
                                .testTag("ten_frame_cell_$idx")
                                .clickable { onToggleCell(idx) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (filled) {
                                Text(
                                    text = "${filledIndices.sorted().indexOf(idx) + 1}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Cercles coloriés : ${filledIndices.size}",
            style = MaterialTheme.typography.titleLarge,
            color = CobaltPrimary
        )
    }
}

@Composable
private fun NumberBondVisual(exercise: MathExercise) {
    val redCount = exercise.bondKnownLeft ?: exercise.bondKnownRight ?: 1
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Branching tree
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(SunshineLight, RoundedCornerShape(14.dp))
                .border(2.dp, SunshineGold, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("${exercise.bondTotal}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        }
        Canvas(modifier = Modifier.size(width = 140.dp, height = 30.dp)) {
            drawLine(Color(0xFF475569), Offset(size.width / 2f, 0f), Offset(size.width * 0.2f, size.height), strokeWidth = 5f)
            drawLine(Color(0xFF475569), Offset(size.width / 2f, 0f), Offset(size.width * 0.8f, size.height), strokeWidth = 5f)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            BondBox(value = exercise.bondKnownLeft?.toString() ?: "?")
            BondBox(value = exercise.bondKnownRight?.toString() ?: "?")
        }
        Spacer(Modifier.height(14.dp))
        // Visual red & blue circle bar
        Row(
            modifier = Modifier
                .background(Color(0xFFF8FAFC), RoundedCornerShape(14.dp))
                .border(1.5.dp, Color(0xFFCBD5E1), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (i in 0 until exercise.bondTotal) {
                val isKnown = i < redCount
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(if (isKnown) CoralRed else Color.White, CircleShape)
                        .border(2.dp, if (isKnown) CoralRed else CobaltPrimary, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun BondBox(value: String) {
    val isMissing = value == "?"
    Box(
        modifier = Modifier
            .size(58.dp)
            .background(if (isMissing) SkySoft else Color.White, RoundedCornerShape(14.dp))
            .border(2.dp, if (isMissing) CobaltPrimary else Color(0xFF475569), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = if (isMissing) CobaltPrimary else MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun NumberStripVisual(a: Int, b: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            for (n in 1..10) {
                val highlighted = n == a || n == b
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(if (highlighted) SunshineGold else Color(0xFFF1F5F9), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$n",
                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 14.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Petit  ◀────────────▶  Grand", style = MaterialTheme.typography.bodyMedium, color = CobaltPrimary)
    }
}

@Composable
private fun PositionTapVisual(
    exercise: MathExercise,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit
) {
    if (!exercise.isVerticalPosition) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("◀ Devant", fontWeight = FontWeight.Bold, color = CobaltPrimary)
                Text("Derrière ▶", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                exercise.positionItems.forEachIndexed { index, kind ->
                    val selected = selectedIndex == index
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) SunshineLight else SkySoft)
                            .border(2.5.dp, if (selected) SunshineGold else Color.Transparent, RoundedCornerShape(16.dp))
                            .testTag("pos_item_$index")
                            .clickable { onSelectIndex(index) }
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        VisualObjectIcon(kind = kind, size = 44.dp)
                    }
                }
            }
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("▲ Haut", fontWeight = FontWeight.Bold, color = CobaltPrimary)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                exercise.positionItems.forEachIndexed { index, kind ->
                    val selected = selectedIndex == index
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) SunshineLight else SkySoft)
                            .border(2.5.dp, if (selected) SunshineGold else Color(0xFFCBD5E1), RoundedCornerShape(14.dp))
                            .testTag("pos_item_$index")
                            .clickable { onSelectIndex(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        VisualObjectIcon(kind = kind, size = 44.dp)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("▼ Bas", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdditionVisual(exercise: MathExercise) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                modifier = Modifier
                    .weight(1f)
                    .background(SkySoft, RoundedCornerShape(16.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                maxItemsInEachRow = 3
            ) {
                repeat(exercise.countA) {
                    VisualObjectIcon(kind = exercise.visualKind, size = 34.dp, tintOverride = Color(0xFFFB8C00))
                }
            }
            Text(
                text = "+",
                style = MaterialTheme.typography.displayLarge,
                color = MintGreen,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
            FlowRow(
                modifier = Modifier
                    .weight(1f)
                    .background(SunshineLight, RoundedCornerShape(16.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                maxItemsInEachRow = 3
            ) {
                if (exercise.countB == 0) {
                    Text("0", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    repeat(exercise.countB) {
                        VisualObjectIcon(kind = exercise.visualKind, size = 34.dp, tintOverride = CobaltPrimary)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "${exercise.countA}  +  ${exercise.countB}  =  ?",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubtractionVisual(exercise: MathExercise) {
    val remaining = (exercise.countA - exercise.countB).coerceAtLeast(0)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 5
        ) {
            for (i in 0 until exercise.countA) {
                val crossed = i >= remaining
                VisualObjectIcon(
                    kind = exercise.visualKind,
                    size = 40.dp,
                    crossedOut = crossed
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "${exercise.countA}  −  ${exercise.countB}  =  ?",
            style = MaterialTheme.typography.headlineMedium,
            color = CoralRed
        )
    }
}

@Composable
private fun DifferenceRowsVisual(exercise: MathExercise) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(exercise.countA) {
                VisualObjectIcon(kind = exercise.visualKind, size = 32.dp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(exercise.countB) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("|", color = CobaltPrimary, fontWeight = FontWeight.Bold)
                    VisualObjectIcon(kind = exercise.secondaryVisualKind, size = 32.dp)
                }
            }
            repeat(exercise.countA - exercise.countB) {
                Spacer(Modifier.size(32.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "${exercise.countA}  −  ${exercise.countB}  =  ?",
            style = MaterialTheme.typography.titleLarge,
            color = CobaltPrimary
        )
    }
}

@Composable
private fun AlignedLengthVisual(exercise: MathExercise) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val startX = 36f
            val unit = (size.width - 72f) / 10f
            // Dotted baseline
            drawLine(
                color = Color(0xFF475569),
                start = Offset(startX, 10f),
                end = Offset(startX, size.height - 10f),
                strokeWidth = 4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )
            // Green ribbon
            drawRoundRect(
                color = MintGreen,
                topLeft = Offset(startX, 22f),
                size = Size(exercise.lengthA * unit, 28f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Red ribbon
            drawRoundRect(
                color = CoralRed,
                topLeft = Offset(startX, 64f),
                size = Size(exercise.lengthB * unit, 28f),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Text("■ ${exercise.lengthLabelA}", color = MintGreen, fontWeight = FontWeight.Bold)
            Text("■ ${exercise.lengthLabelB}", color = CoralRed, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun GridBlocksLengthVisual(exercise: MathExercise) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        val cols = 11
        val cellW = (size.width - 16f) / cols
        val cellH = 36f
        val topY = 42f
        val startX = 8f

        // Pencil above grid
        val pStart = startX + exercise.lengthStartA * cellW
        val pWidth = exercise.lengthA * cellW
        drawRoundRect(
            color = SunshineGold,
            topLeft = Offset(pStart, 10f),
            size = Size(pWidth - 18f, 24f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        val tip = Path().apply {
            moveTo(pStart + pWidth - 18f, 10f)
            lineTo(pStart + pWidth, 22f)
            lineTo(pStart + pWidth - 18f, 34f)
            close()
        }
        drawPath(tip, Color(0xFF5D4037))

        // Grid cells
        for (c in 0 until cols) {
            val isMeasured = c >= exercise.lengthStartA && c < exercise.lengthStartA + exercise.lengthA
            drawRect(
                color = if (isMeasured) SkySoft else Color.White,
                topLeft = Offset(startX + c * cellW, topY),
                size = Size(cellW, cellH)
            )
            drawRect(
                color = Color(0xFF94A3B8),
                topLeft = Offset(startX + c * cellW, topY),
                size = Size(cellW, cellH),
                style = Stroke(width = 2f)
            )
        }
    }
}

@Composable
private fun PictographVisual(exercise: MathExercise) {
    val maxRows = 8
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        exercise.pictographColumns.forEach { col ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                for (row in maxRows downTo 1) {
                    val filled = row <= col.count
                    Box(
                        modifier = Modifier
                            .size(width = 64.dp, height = 24.dp)
                            .border(1.dp, Color(0xFFCBD5E1))
                            .background(if (filled) col.color.copy(alpha = 0.22f) else Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        VisualObjectIcon(
                            kind = col.kind,
                            size = 18.dp,
                            tintOverride = if (filled) col.color else Color(0xFFCBD5E1)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = col.label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TensOnesVisual(exercise: MathExercise) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ten-rods
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(exercise.countA) {
                    Column(
                        modifier = Modifier
                            .background(Color(0xFFBBDEFB), RoundedCornerShape(6.dp))
                            .border(1.5.dp, CobaltPrimary, RoundedCornerShape(6.dp))
                            .padding(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        repeat(10) {
                            Box(
                                modifier = Modifier
                                    .size(width = 16.dp, height = 8.dp)
                                    .background(Color(0xFF29B6F6))
                            )
                        }
                    }
                }
            }
            // Unit cubes
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                maxItemsInEachRow = 5
            ) {
                repeat(exercise.countB) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(SunshineGold, RoundedCornerShape(3.dp))
                            .border(1.dp, Color(0xFFE65100), RoundedCornerShape(3.dp))
                    )
                }
            }
        }
        if (exercise.countC != 0) {
            Spacer(Modifier.height(10.dp))
            val sign = if (exercise.countC > 0) "+" else "−"
            val absC = kotlin.math.abs(exercise.countC)
            Text(
                text = "Garde 10, puis calcule : ${exercise.countB} $sign $absC",
                style = MaterialTheme.typography.titleMedium,
                color = CobaltPrimary
            )
        }
    }
}

@Composable
private fun NumberLineHopVisual(exercise: MathExercise) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
        ) {
            val left = 20f
            val right = size.width - 20f
            val yLine = size.height * 0.65f
            val step = (right - left) / 20f

            drawLine(Color(0xFF334155), Offset(left, yLine), Offset(right, yLine), strokeWidth = 4f)
            for (i in 0..20) {
                val x = left + i * step
                val tickH = if (i % 5 == 0) 16f else 10f
                drawLine(Color(0xFF334155), Offset(x, yLine - tickH), Offset(x, yLine + tickH), strokeWidth = 3f)
            }

            // Start marker
            val sx = left + exercise.numberLineStart * step
            drawCircle(CobaltPrimary, radius = 10f, center = Offset(sx, yLine))

            // Hop arcs
            val dir = if (exercise.numberLineDelta >= 0) 1 else -1
            val hops = kotlin.math.abs(exercise.numberLineDelta)
            for (h in 0 until hops) {
                val x0 = left + (exercise.numberLineStart + h * dir) * step
                val x1 = left + (exercise.numberLineStart + (h + 1) * dir) * step
                val arcPath = Path().apply {
                    moveTo(x0, yLine - 10f)
                    quadraticTo((x0 + x1) / 2f, yLine - 44f, x1, yLine - 10f)
                }
                drawPath(arcPath, CoralRed, style = Stroke(width = 3.5f))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            for (n in listOf(0, 5, 10, 15, 20)) {
                Text("$n", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Départ : ${exercise.numberLineStart}",
            style = MaterialTheme.typography.titleMedium,
            color = CobaltPrimary
        )
    }
}

@Composable
private fun AnalogClockVisual(
    hour: Int,
    halfPast: Boolean,
    hideMinuteHand: Boolean
) {
    Canvas(modifier = Modifier.size(164.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.46f

        drawCircle(Color.White, radius = r, center = Offset(cx, cy))
        drawCircle(CobaltPrimary, radius = r, center = Offset(cx, cy), style = Stroke(width = 7f))

        // Hour markers 1..12
        for (i in 1..12) {
            val angle = ((i * 30.0) - 90.0) * Math.PI / 180.0
            val outer = Offset(cx + r * 0.88f * cos(angle).toFloat(), cy + r * 0.88f * sin(angle).toFloat())
            val inner = Offset(cx + r * 0.74f * cos(angle).toFloat(), cy + r * 0.74f * sin(angle).toFloat())
            drawLine(
                color = if (i % 3 == 0) Color(0xFF1E293B) else Color(0xFF64748B),
                start = inner,
                end = outer,
                strokeWidth = if (i % 3 == 0) 5f else 3f,
                cap = StrokeCap.Round
            )
        }

        // Hour hand (short, coral)
        val hourAngleDeg = ((hour % 12) * 30.0 + if (halfPast) 15.0 else 0.0) - 90.0
        val hourRad = hourAngleDeg * Math.PI / 180.0
        drawLine(
            color = CoralRed,
            start = Offset(cx, cy),
            end = Offset(cx + r * 0.50f * cos(hourRad).toFloat(), cy + r * 0.50f * sin(hourRad).toFloat()),
            strokeWidth = 9f,
            cap = StrokeCap.Round
        )

        // Minute hand (long, cobalt)
        if (!hideMinuteHand) {
            val minAngleDeg = (if (halfPast) 180.0 else 0.0) - 90.0
            val minRad = minAngleDeg * Math.PI / 180.0
            drawLine(
                color = CobaltPrimary,
                start = Offset(cx, cy),
                end = Offset(cx + r * 0.76f * cos(minRad).toFloat(), cy + r * 0.76f * sin(minRad).toFloat()),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
        }

        drawCircle(Color(0xFF1E293B), radius = 8f, center = Offset(cx, cy))
    }
}

@Composable
private fun ThreeNumbersStepVisual(exercise: MathExercise) {
    val step1 = if (exercise.op1 == "+") exercise.countA + exercise.countB else exercise.countA - exercise.countB
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "${exercise.countA}  ${exercise.op1}  ${exercise.countB}  ${exercise.op2}  ${exercise.countC}  =  ?",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(SunshineLight, RoundedCornerShape(10.dp))
                    .border(1.5.dp, SunshineGold, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Étape 1 : ${exercise.countA} ${exercise.op1} ${exercise.countB} = $step1",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE65100)
                )
            }
            Text("➔", fontWeight = FontWeight.Bold, color = CobaltPrimary)
            Box(
                modifier = Modifier
                    .background(SkySoft, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "$step1 ${exercise.op2} ${exercise.countC} = ?",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = CobaltPrimary
                )
            }
        }
    }
}
