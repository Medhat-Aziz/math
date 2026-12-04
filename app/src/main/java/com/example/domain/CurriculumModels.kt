package com.example.domain

import androidx.compose.ui.graphics.Color

enum class VisualKind {
    CAT, DOG, FROG, APPLE, ORANGE, BALLOON, FLOWER, FISH, BUTTERFLY, CAR, STAR, CIRCLE, TRIANGLE, SQUARE
}

enum class ExerciseFormat {
    COUNT_AND_CHOOSE,
    TEN_FRAME_FILL,
    NUMBER_BOND,
    COMPARE_NUMBERS,
    POSITION_TAP,
    ADDITION_STORY,
    SUBTRACTION_STORY,
    DIFFERENCE_ROWS,
    LENGTH_ALIGNED,
    LENGTH_GRID_BLOCKS,
    PICTOGRAPH_READ,
    TENS_ONES_BLOCKS,
    NUMBER_LINE_HOP,
    CLOCK_READ,
    CLOCK_SET_HAND,
    THREE_NUMBERS_STEP
}

data class ChapterInfo(
    val id: String,
    val number: Int,
    val title: String,
    val subtitle: String,
    val totalLessons: Int,
    val accentColor: Color,
    val mascotName: String
)

data class ExerciseChoice(
    val id: String,
    val label: String,
    val numericValue: Int? = null
)

data class PictographColumn(
    val label: String,
    val count: Int,
    val color: Color,
    val kind: VisualKind
)

data class MathExercise(
    val id: String,
    val chapterId: String,
    val chapterNumber: Int,
    val lessonId: String,
    val format: ExerciseFormat,
    val questionFr: String,
    val spokenPromptFr: String,
    val hintFr: String,
    val choices: List<ExerciseChoice>,
    val correctChoiceId: String,
    val correctAnswerText: String,
    // Visual parameters depending on format
    val visualKind: VisualKind = VisualKind.APPLE,
    val secondaryVisualKind: VisualKind = VisualKind.ORANGE,
    val countA: Int = 0,
    val countB: Int = 0,
    val countC: Int = 0,
    val bondTotal: Int = 5,
    val bondKnownLeft: Int? = null,
    val bondKnownRight: Int? = null,
    val targetOrdinalIndex: Int = 0,
    val positionDirection: String = "Devant", // Devant, Derrière, Gauche, Droite, Haut, Bas
    val isVerticalPosition: Boolean = false,
    val positionItems: List<VisualKind> = emptyList(),
    val lengthA: Int = 5,
    val lengthB: Int = 3,
    val lengthStartA: Int = 0,
    val lengthStartB: Int = 0,
    val lengthLabelA: String = "Crayon vert",
    val lengthLabelB: String = "Crayon rouge",
    val askLongest: Boolean = true,
    val pictographColumns: List<PictographColumn> = emptyList(),
    val numberLineStart: Int = 0,
    val numberLineDelta: Int = 0,
    val clockHour: Int = 8,
    val clockHalfPast: Boolean = false,
    val op1: String = "+",
    val op2: String = "+"
)
