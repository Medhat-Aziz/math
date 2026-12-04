package com.example.domain

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.random.Random

object CurriculumCatalog {
    val chapters: List<ChapterInfo> = listOf(
        ChapterInfo(
            id = "ch_1",
            number = 1,
            title = "Les nombres jusqu'à 10",
            subtitle = "Compter, décomposer 5 à 10, comparer et zéro",
            totalLessons = 13,
            accentColor = Color(0xFF1E88E5),
            mascotName = "Intelligent"
        ),
        ChapterInfo(
            id = "ch_2",
            number = 2,
            title = "Quelle est la position ?",
            subtitle = "Devant, derrière, haut, bas, gauche et droite",
            totalLessons = 2,
            accentColor = Color(0xFF00897B),
            mascotName = "Génie"
        ),
        ChapterInfo(
            id = "ch_3",
            number = 3,
            title = "Addition",
            subtitle = "Mettre ensemble, ajouter et addition avec 0",
            totalLessons = 4,
            accentColor = Color(0xFF2E9E5B),
            mascotName = "Doué"
        ),
        ChapterInfo(
            id = "ch_4",
            number = 4,
            title = "Soustraction",
            subtitle = "Combien reste-t-il, zéro et la différence",
            totalLessons = 5,
            accentColor = Color(0xFFE53935),
            mascotName = "Intelligent"
        ),
        ChapterInfo(
            id = "ch_5",
            number = 5,
            title = "Comparer les longueurs",
            subtitle = "Aligner une extrémité et compter les blocs",
            totalLessons = 3,
            accentColor = Color(0xFFF57C00),
            mascotName = "Génie"
        ),
        ChapterInfo(
            id = "ch_6",
            number = 6,
            title = "Représenter les données",
            subtitle = "Graphiques en images et comparer les résultats",
            totalLessons = 3,
            accentColor = Color(0xFF8E24AA),
            mascotName = "Doué"
        ),
        ChapterInfo(
            id = "ch_7",
            number = 7,
            title = "Nombres supérieurs à 10",
            subtitle = "Dizaines, unités jusqu'à 39 et droite numérique",
            totalLessons = 6,
            accentColor = Color(0xFF039BE5),
            mascotName = "Génie"
        ),
        ChapterInfo(
            id = "ch_8",
            number = 8,
            title = "Lire l'horloge",
            subtitle = "L'heure pile et et demie sur une horloge",
            totalLessons = 1,
            accentColor = Color(0xFFD81B60),
            mascotName = "Intelligent"
        ),
        ChapterInfo(
            id = "ch_9",
            number = 9,
            title = "Opérations avec 3 nombres",
            subtitle = "Calculer de gauche à droite avec + et -",
            totalLessons = 3,
            accentColor = Color(0xFF5E35B1),
            mascotName = "Doué"
        )
    )

    fun getChapter(chapterId: String): ChapterInfo {
        return chapters.firstOrNull { it.id == chapterId } ?: chapters.first()
    }
}

object ExerciseGenerator {
    private fun numericChoices(correct: Int, minVal: Int = 0, maxVal: Int = 20): List<ExerciseChoice> {
        val set = linkedSetOf(correct)
        var guard = 0
        while (set.size < 4 && guard < 40) {
            guard++
            val delta = listOf(-3, -2, -1, 1, 2, 3, 4).random()
            val candidate = (correct + delta).coerceIn(minVal, maxVal)
            set.add(candidate)
        }
        while (set.size < 4) {
            set.add((minVal..maxVal).random())
        }
        return set.shuffled().map { n ->
            ExerciseChoice(id = "num_$n", label = n.toString(), numericValue = n)
        }
    }

    fun generateSession(chapterId: String, count: Int = 5): List<MathExercise> {
        return when (chapterId) {
            "ch_1" -> List(count) { idx -> generateCh1(idx) }
            "ch_2" -> List(count) { idx -> generateCh2(idx) }
            "ch_3" -> List(count) { idx -> generateCh3(idx) }
            "ch_4" -> List(count) { idx -> generateCh4(idx) }
            "ch_5" -> List(count) { idx -> generateCh5(idx) }
            "ch_6" -> List(count) { idx -> generateCh6(idx) }
            "ch_7" -> List(count) { idx -> generateCh7(idx) }
            "ch_8" -> List(count) { idx -> generateCh8(idx) }
            "ch_9" -> List(count) { idx -> generateCh9(idx) }
            else -> List(count) { idx -> generateCh1(idx) }
        }
    }

    private fun generateCh1(idx: Int): MathExercise {
        return when (idx % 4) {
            0 -> {
                val target = listOf(3, 4, 5, 6, 7, 8, 9, 0).random()
                val kind = listOf(VisualKind.CAT, VisualKind.FROG, VisualKind.ORANGE, VisualKind.BALLOON).random()
                val itemName = when (kind) {
                    VisualKind.CAT -> "chats"
                    VisualKind.FROG -> "grenouilles"
                    VisualKind.ORANGE -> "oranges"
                    else -> "ballons"
                }
                val q = if (target == 0) {
                    "Combien y a-t-il d'objets ? S'il n'y a rien, choisis 0."
                } else {
                    "Touche chaque image pour compter. Combien y a-t-il de $itemName ?"
                }
                MathExercise(
                    id = "ch1_$idx",
                    chapterId = "ch_1",
                    chapterNumber = 1,
                    lessonId = if (target == 0) "1-13" else if (target <= 5) "1-3" else "1-6",
                    format = ExerciseFormat.COUNT_AND_CHOOSE,
                    questionFr = q,
                    spokenPromptFr = q,
                    hintFr = "Pointe chaque objet avec ton doigt et compte : Un, deux, trois... S'il n'y a rien, c'est zéro !",
                    choices = numericChoices(target, 0, 10),
                    correctChoiceId = "num_$target",
                    correctAnswerText = target.toString(),
                    visualKind = kind,
                    countA = target
                )
            }
            1 -> {
                val total = (5..10).random()
                val left = (1 until total).random()
                val right = total - left
                val askRight = Random.nextBoolean()
                val missing = if (askRight) right else left
                val q = "Quels sont les deux nombres qui font $total ? Trouve le nombre manquant."
                MathExercise(
                    id = "ch1_$idx",
                    chapterId = "ch_1",
                    chapterNumber = 1,
                    lessonId = "1-${total - 1}",
                    format = ExerciseFormat.NUMBER_BOND,
                    questionFr = q,
                    spokenPromptFr = "Quels sont les deux nombres qui font $total ? Tu connais ${if (askRight) left else right}. Quel nombre manque ?",
                    hintFr = "Regarde les $total cercles. Colorie ${if (askRight) left else right} cercles rouges et compte ceux qui restent !",
                    choices = numericChoices(missing, 1, 9),
                    correctChoiceId = "num_$missing",
                    correctAnswerText = missing.toString(),
                    bondTotal = total,
                    bondKnownLeft = if (askRight) left else null,
                    bondKnownRight = if (askRight) null else right
                )
            }
            2 -> {
                val target = (2..9).random()
                val q = "Remplis la grille de 10 pour montrer le nombre $target !"
                MathExercise(
                    id = "ch1_$idx",
                    chapterId = "ch_1",
                    chapterNumber = 1,
                    lessonId = "1-5",
                    format = ExerciseFormat.TEN_FRAME_FILL,
                    questionFr = q,
                    spokenPromptFr = q,
                    hintFr = "Touche les cercles un par un jusqu'à avoir $target cercles coloriés.",
                    choices = listOf(ExerciseChoice("valider", "Vérifier", target)),
                    correctChoiceId = "valider",
                    correctAnswerText = target.toString(),
                    countA = target
                )
            }
            else -> {
                val a = (1..10).random()
                var b = (1..10).random()
                while (b == a) b = (1..10).random()
                val askLargest = Random.nextBoolean()
                val answer = if (askLargest) maxOf(a, b) else minOf(a, b)
                val q = if (askLargest) {
                    "Choisis le plus GRAND nombre entre $a et $b."
                } else {
                    "Choisis le plus PETIT nombre entre $a et $b."
                }
                MathExercise(
                    id = "ch1_$idx",
                    chapterId = "ch_1",
                    chapterNumber = 1,
                    lessonId = "1-12",
                    format = ExerciseFormat.COMPARE_NUMBERS,
                    questionFr = q,
                    spokenPromptFr = q,
                    hintFr = "Les nombres deviennent plus grands vers la droite : 1, 2, 3, 4, 5, 6, 7, 8, 9, 10.",
                    choices = listOf(
                        ExerciseChoice("num_$a", a.toString(), a),
                        ExerciseChoice("num_$b", b.toString(), b)
                    ),
                    correctChoiceId = "num_$answer",
                    correctAnswerText = answer.toString(),
                    countA = a,
                    countB = b,
                    askLongest = askLargest
                )
            }
        }
    }

    private fun generateCh2(idx: Int): MathExercise {
        val items = listOf(
            VisualKind.CAT,
            VisualKind.FROG,
            VisualKind.DOG,
            VisualKind.APPLE,
            VisualKind.ORANGE
        ).shuffled()
        val vertical = idx % 2 == 1
        return if (!vertical) {
            val fromFront = Random.nextBoolean()
            val dir = if (fromFront) "Devant" else "Derrière"
            val ordinal = (1..items.size).random()
            val targetIdx = if (fromFront) ordinal - 1 else items.size - ordinal
            val ordStr = if (ordinal == 1) "1er" else "${ordinal}ème"
            val q = "Touche le $ordStr animal/objet à partir de $dir."
            MathExercise(
                id = "ch2_$idx",
                chapterId = "ch_2",
                chapterNumber = 2,
                lessonId = "2-1",
                format = ExerciseFormat.POSITION_TAP,
                questionFr = q,
                spokenPromptFr = "Regarde la file de $dir à Derrière. Touche le $ordStr à partir de $dir.",
                hintFr = "Commence à compter 1, 2, 3 à partir du côté marqué $dir !",
                choices = items.indices.map { i -> ExerciseChoice("pos_$i", "Position ${i + 1}", i + 1) },
                correctChoiceId = "pos_$targetIdx",
                correctAnswerText = ordStr,
                targetOrdinalIndex = targetIdx,
                positionDirection = dir,
                isVerticalPosition = false,
                positionItems = items
            )
        } else {
            val fromTop = Random.nextBoolean()
            val dir = if (fromTop) "Haut" else "Bas"
            val stack = items.take(4)
            val ordinal = (1..stack.size).random()
            val targetIdx = if (fromTop) ordinal - 1 else stack.size - ordinal
            val ordStr = if (ordinal == 1) "1er" else "${ordinal}ème"
            val q = "Touche l'image qui est à la ${ordStr} place à partir du $dir."
            MathExercise(
                id = "ch2_$idx",
                chapterId = "ch_2",
                chapterNumber = 2,
                lessonId = "2-2",
                format = ExerciseFormat.POSITION_TAP,
                questionFr = q,
                spokenPromptFr = q,
                hintFr = "Vérifie d'où tu commences à compter : à partir du $dir !",
                choices = stack.indices.map { i -> ExerciseChoice("pos_$i", "Position ${i + 1}", i + 1) },
                correctChoiceId = "pos_$targetIdx",
                correctAnswerText = ordStr,
                targetOrdinalIndex = targetIdx,
                positionDirection = dir,
                isVerticalPosition = true,
                positionItems = stack
            )
        }
    }

    private fun generateCh3(idx: Int): MathExercise {
        val withZero = idx == 2
        val a = (1..6).random()
        val b = if (withZero) 0 else (1..(10 - a).coerceAtLeast(1)).random()
        val total = a + b
        val scenarios = listOf(
            Triple(VisualKind.FISH, "poissons orange", "poissons bleus"),
            Triple(VisualKind.CAT, "chats", "autres chats arrivent"),
            Triple(VisualKind.APPLE, "pommes rouges", "pommes dans le 2ème panier"),
            Triple(VisualKind.BALLOON, "ballons", "ballons de plus")
        )
        val sc = scenarios[idx % scenarios.size]
        val q = if (b == 0) {
            "Il y a $a ${sc.second} et 0 ${sc.third}. Combien y en a-t-il au total ? ($a + 0)"
        } else {
            "Il y a $a ${sc.second}. On ajoute $b ${sc.third}. Combien y en a-t-il au total ?"
        }
        return MathExercise(
            id = "ch3_$idx",
            chapterId = "ch_3",
            chapterNumber = 3,
            lessonId = if (b == 0) "3-3" else "3-2",
            format = ExerciseFormat.ADDITION_STORY,
            questionFr = q,
            spokenPromptFr = q,
            hintFr = if (b == 0) "Quand tu ajoutes zéro à un nombre, le nombre reste le même !" else "Mets $a et $b ensemble : compte tous les dessins !",
            choices = numericChoices(total, 0, 10),
            correctChoiceId = "num_$total",
            correctAnswerText = "$a + $b = $total",
            visualKind = sc.first,
            countA = a,
            countB = b
        )
    }

    private fun generateCh4(idx: Int): MathExercise {
        return when (idx % 3) {
            0 -> {
                val total = (4..10).random()
                val take = (1 until total).random()
                val left = total - take
                val q = "Il y a $total papillons. $take s'envolent. Combien en reste-t-il ? ($total - $take)"
                MathExercise(
                    id = "ch4_$idx",
                    chapterId = "ch_4",
                    chapterNumber = 4,
                    lessonId = "4-2",
                    format = ExerciseFormat.SUBTRACTION_STORY,
                    questionFr = q,
                    spokenPromptFr = q,
                    hintFr = "Touche $take papillons pour les enlever, puis compte ceux qui restent !",
                    choices = numericChoices(left, 0, 10),
                    correctChoiceId = "num_$left",
                    correctAnswerText = "$total - $take = $left",
                    visualKind = VisualKind.BUTTERFLY,
                    countA = total,
                    countB = take
                )
            }
            1 -> {
                val total = (2..8).random()
                val same = Random.nextBoolean()
                val take = if (same) total else 0
                val left = total - take
                val q = if (same) {
                    "Il y a $total pommes. Tu manges les $total pommes. Combien en reste-t-il ?"
                } else {
                    "Il y a $total oranges dans le panier. Tu n'en manges aucune (0). Combien en reste-t-il ?"
                }
                MathExercise(
                    id = "ch4_$idx",
                    chapterId = "ch_4",
                    chapterNumber = 4,
                    lessonId = "4-3",
                    format = ExerciseFormat.SUBTRACTION_STORY,
                    questionFr = q,
                    spokenPromptFr = q,
                    hintFr = if (same) "Quand tu soustrais un nombre de lui-même, la réponse est 0." else "Quand tu soustrais 0 d'un nombre, le nombre reste le même.",
                    choices = numericChoices(left, 0, 10),
                    correctChoiceId = "num_$left",
                    correctAnswerText = "$total - $take = $left",
                    visualKind = if (same) VisualKind.APPLE else VisualKind.ORANGE,
                    countA = total,
                    countB = take
                )
            }
            else -> {
                val apples = (5..9).random()
                val oranges = (2 until apples).random()
                val diff = apples - oranges
                val q = "Quelle est la différence entre les $apples pommes et les $oranges oranges ?"
                MathExercise(
                    id = "ch4_$idx",
                    chapterId = "ch_4",
                    chapterNumber = 4,
                    lessonId = "4-4",
                    format = ExerciseFormat.DIFFERENCE_ROWS,
                    questionFr = q,
                    spokenPromptFr = q,
                    hintFr = "Fais correspondre chaque pomme avec une orange, puis compte les pommes en plus ! ($apples - $oranges)",
                    choices = numericChoices(diff, 1, 9),
                    correctChoiceId = "num_$diff",
                    correctAnswerText = "$apples - $oranges = $diff",
                    visualKind = VisualKind.APPLE,
                    secondaryVisualKind = VisualKind.ORANGE,
                    countA = apples,
                    countB = oranges
                )
            }
        }
    }

    private fun generateCh5(idx: Int): MathExercise {
        return if (idx % 2 == 0) {
            val lenA = (4..9).random()
            var lenB = (3..9).random()
            while (lenB == lenA) lenB = (3..9).random()
            val askLong = Random.nextBoolean()
            val winnerId = if ((askLong && lenA > lenB) || (!askLong && lenA < lenB)) "obj_a" else "obj_b"
            val q = if (askLong) "Observe bien l'alignement. Quel ruban est le plus LONG ?" else "Quel ruban est le plus COURT ?"
            MathExercise(
                id = "ch5_$idx",
                chapterId = "ch_5",
                chapterNumber = 5,
                lessonId = "5-1",
                format = ExerciseFormat.LENGTH_ALIGNED,
                questionFr = q,
                spokenPromptFr = q,
                hintFr = "Les deux rubans sont alignés à une extrémité. Regarde celui qui dépasse le plus !",
                choices = listOf(
                    ExerciseChoice("obj_a", "Ruban vert"),
                    ExerciseChoice("obj_b", "Ruban rouge")
                ),
                correctChoiceId = winnerId,
                correctAnswerText = if (winnerId == "obj_a") "Ruban vert" else "Ruban rouge",
                lengthA = lenA,
                lengthB = lenB,
                lengthLabelA = "Ruban vert",
                lengthLabelB = "Ruban rouge",
                askLongest = askLong
            )
        } else {
            val blocksA = (4..8).random()
            val startA = (1..3).random()
            val q = "Compte les carrés de la grille : combien de blocs mesure le crayon ?"
            MathExercise(
                id = "ch5_$idx",
                chapterId = "ch_5",
                chapterNumber = 5,
                lessonId = "5-3",
                format = ExerciseFormat.LENGTH_GRID_BLOCKS,
                questionFr = q,
                spokenPromptFr = q,
                hintFr = "Ne regarde pas où il commence : compte chaque bloc bleu sous le crayon !",
                choices = numericChoices(blocksA, 2, 10),
                correctChoiceId = "num_$blocksA",
                correctAnswerText = "$blocksA blocs",
                lengthA = blocksA,
                lengthStartA = startA
            )
        }
    }

    private fun generateCh6(idx: Int): MathExercise {
        val counts = listOf(2, 4, 6, 8).shuffled()
        val cols = listOf(
            PictographColumn("Fraises", counts[0], Color(0xFFE53935), VisualKind.APPLE),
            PictographColumn("Oranges", counts[1], Color(0xFFFB8C00), VisualKind.ORANGE),
            PictographColumn("Étoiles", counts[2], Color(0xFFFBC02D), VisualKind.STAR),
            PictographColumn("Cercles", counts[3], Color(0xFF1E88E5), VisualKind.CIRCLE)
        )
        return when (idx % 3) {
            0 -> {
                val maxCol = cols.maxBy { it.count }
                val q = "Regarde le tableau d'images. Lequel en a le PLUS ?"
                MathExercise(
                    id = "ch6_$idx",
                    chapterId = "ch_6",
                    chapterNumber = 6,
                    lessonId = "6-2",
                    format = ExerciseFormat.PICTOGRAPH_READ,
                    questionFr = q,
                    spokenPromptFr = q,
                    hintFr = "Regarde la colonne la plus haute dans le tableau !",
                    choices = cols.map { ExerciseChoice("col_${it.label}", it.label) },
                    correctChoiceId = "col_${maxCol.label}",
                    correctAnswerText = maxCol.label,
                    pictographColumns = cols
                )
            }
            1 -> {
                val minCol = cols.minBy { it.count }
                val q = "Regarde le tableau d'images. Lequel en a le MOINS ?"
                MathExercise(
                    id = "ch6_$idx",
                    chapterId = "ch_6",
                    chapterNumber = 6,
                    lessonId = "6-2",
                    format = ExerciseFormat.PICTOGRAPH_READ,
                    questionFr = q,
                    spokenPromptFr = q,
                    hintFr = "Regarde la colonne qui a le moins de cases coloriées.",
                    choices = cols.map { ExerciseChoice("col_${it.label}", it.label) },
                    correctChoiceId = "col_${minCol.label}",
                    correctAnswerText = minCol.label,
                    pictographColumns = cols
                )
            }
            else -> {
                val targetCol = cols.random()
                val q = "Compte dans le tableau : combien de « ${targetCol.label} » sont coloriés ?"
                MathExercise(
                    id = "ch6_$idx",
                    chapterId = "ch_6",
                    chapterNumber = 6,
                    lessonId = "6-1",
                    format = ExerciseFormat.PICTOGRAPH_READ,
                    questionFr = q,
                    spokenPromptFr = q,
                    hintFr = "Compte les cases coloriées de bas en haut dans la colonne ${targetCol.label}.",
                    choices = numericChoices(targetCol.count, 1, 10),
                    correctChoiceId = "num_${targetCol.count}",
                    correctAnswerText = targetCol.count.toString(),
                    pictographColumns = cols
                )
            }
        }
    }

    private fun generateCh7(idx: Int): MathExercise {
        return when (idx % 3) {
            0 -> {
                val tens = listOf(1, 1, 2, 3).random()
                val ones = (1..9).random()
                val value = tens * 10 + ones
                val q = "Compte les barres de 10 et les petits cubes. Quel est ce nombre ?"
                MathExercise(
                    id = "ch7_$idx",
                    chapterId = "ch_7",
                    chapterNumber = 7,
                    lessonId = if (tens == 1) "7-1" else "7-6",
                    format = ExerciseFormat.TENS_ONES_BLOCKS,
                    questionFr = q,
                    spokenPromptFr = q,
                    hintFr = "Chaque grande barre vaut 10. Compte les groupes de 10, puis ajoute les petits cubes !",
                    choices = numericChoices(value, 11, 39),
                    correctChoiceId = "num_$value",
                    correctAnswerText = value.toString(),
                    countA = tens,
                    countB = ones
                )
            }
            1 -> {
                val start = (8..13).random()
                val add = Random.nextBoolean()
                val delta = if (add) (2..6).random() else -(2..6).random()
                val target = start + delta
                val q = if (delta > 0) {
                    "Sur la droite numérique, le lapin part de $start et fait $delta sauts vers la droite. Où arrive-t-il ?"
                } else {
                    "Sur la droite numérique, le lapin part de $start et recule de ${abs(delta)} sauts vers la gauche. Où arrive-t-il ?"
                }
                MathExercise(
                    id = "ch7_$idx",
                    chapterId = "ch_7",
                    chapterNumber = 7,
                    lessonId = "7-3",
                    format = ExerciseFormat.NUMBER_LINE_HOP,
                    questionFr = q,
                    spokenPromptFr = q,
                    hintFr = "Sur une droite numérique, les nombres deviennent plus grands vers la droite et plus petits vers la gauche.",
                    choices = numericChoices(target, 0, 20),
                    correctChoiceId = "num_$target",
                    correctAnswerText = target.toString(),
                    numberLineStart = start,
                    numberLineDelta = delta
                )
            }
            else -> {
                val isAdd = Random.nextBoolean()
                val base = (11..16).random()
                val operand = if (isAdd) (1..(19 - base)).random() else (1..(base - 10)).random()
                val result = if (isAdd) base + operand else base - operand
                val opStr = if (isAdd) "+" else "-"
                val q = "Calcule en gardant 10 : $base $opStr $operand = ?"
                MathExercise(
                    id = "ch7_$idx",
                    chapterId = "ch_7",
                    chapterNumber = 7,
                    lessonId = "7-5",
                    format = ExerciseFormat.TENS_ONES_BLOCKS,
                    questionFr = q,
                    spokenPromptFr = "Calcule $base ${if (isAdd) "plus" else "moins"} $operand",
                    hintFr = "Garde 10 de côté, puis calcule avec les unités (${base - 10} $opStr $operand) !",
                    choices = numericChoices(result, 10, 20),
                    correctChoiceId = "num_$result",
                    correctAnswerText = result.toString(),
                    countA = base / 10,
                    countB = base % 10,
                    countC = if (isAdd) operand else -operand
                )
            }
        }
    }

    private fun generateCh8(idx: Int): MathExercise {
        val hour = (1..12).random()
        val halfPast = idx % 2 == 1
        val hourWord = when (hour) {
            1 -> "une heure"
            else -> "$hour heures"
        }
        val expectedText = if (halfPast) "Il est $hourWord et demie" else "Il est $hourWord"

        return if (idx % 3 != 2) {
            val wrong1 = "Il est ${(hour % 12) + 1} heures${if (halfPast) " et demie" else ""}"
            val wrong2 = "Il est $hourWord${if (!halfPast) " et demie" else ""}"
            val wrong3 = "Il est ${if (hour == 1) 12 else hour - 1} heures"
            val choices = listOf(expectedText, wrong1, wrong2, wrong3)
                .distinct()
                .shuffled()
                .mapIndexed { i, text -> ExerciseChoice("clk_$i", text) }
            val correctId = choices.first { it.label == expectedText }.id
            MathExercise(
                id = "ch8_$idx",
                chapterId = "ch_8",
                chapterNumber = 8,
                lessonId = "8-1",
                format = ExerciseFormat.CLOCK_READ,
                questionFr = "Quelle heure est-il sur cette horloge ?",
                spokenPromptFr = "Regarde la petite aiguille et la grande aiguille. Quelle heure est-il ?",
                hintFr = "La petite aiguille indique l'heure. Quand la grande aiguille est sur 12 c'est l'heure pile, sur 6 on dit et demie !",
                choices = choices,
                correctChoiceId = correctId,
                correctAnswerText = expectedText,
                clockHour = hour,
                clockHalfPast = halfPast
            )
        } else {
            val correctPos = if (halfPast) 6 else 12
            MathExercise(
                id = "ch8_$idx",
                chapterId = "ch_8",
                chapterNumber = 8,
                lessonId = "8-1",
                format = ExerciseFormat.CLOCK_SET_HAND,
                questionFr = "Où va la grande aiguille pour montrer « $hourWord${if (halfPast) " et demie" else ""} » ?",
                spokenPromptFr = "Pour montrer $hourWord${if (halfPast) " et demie" else ""}, sur quel chiffre doit pointer la grande aiguille ?",
                hintFr = "La grande aiguille pointe sur 12 pour l'heure pile, et sur 6 pour « et demie ».",
                choices = listOf(
                    ExerciseChoice("hand_12", "Sur le 12 (heure pile)", 12),
                    ExerciseChoice("hand_6", "Sur le 6 (et demie)", 6)
                ),
                correctChoiceId = "hand_$correctPos",
                correctAnswerText = if (halfPast) "Sur le 6" else "Sur le 12",
                clockHour = hour,
                clockHalfPast = halfPast
            )
        }
    }

    private fun generateCh9(idx: Int): MathExercise {
        return when (idx % 3) {
            0 -> {
                val a = (2..5).random()
                val b = (1..4).random()
                val c = (1..4).random()
                val total = a + b + c
                val q = "Il y a $a chats, $b de plus viennent, puis encore $c. Calcule : $a + $b + $c = ?"
                MathExercise(
                    id = "ch9_$idx",
                    chapterId = "ch_9",
                    chapterNumber = 9,
                    lessonId = "9-1",
                    format = ExerciseFormat.THREE_NUMBERS_STEP,
                    questionFr = q,
                    spokenPromptFr = "Calcule de gauche à droite : $a plus $b plus $c",
                    hintFr = "Additionne toujours de gauche à droite : d'abord $a + $b = ${a + b}, puis ajoute $c !",
                    choices = numericChoices(total, 1, 15),
                    correctChoiceId = "num_$total",
                    correctAnswerText = total.toString(),
                    countA = a,
                    countB = b,
                    countC = c,
                    op1 = "+",
                    op2 = "+"
                )
            }
            1 -> {
                val a = (7..12).random()
                val b = (1..4).random()
                val c = (1..(a - b).coerceAtLeast(1)).random()
                val total = a - b - c
                val q = "Il y avait $a biscuits. Tu en manges $b, puis $c. Calcule : $a - $b - $c = ?"
                MathExercise(
                    id = "ch9_$idx",
                    chapterId = "ch_9",
                    chapterNumber = 9,
                    lessonId = "9-2",
                    format = ExerciseFormat.THREE_NUMBERS_STEP,
                    questionFr = q,
                    spokenPromptFr = "Soustrais de gauche à droite : $a moins $b moins $c",
                    hintFr = "D'abord calcule $a - $b = ${a - b}, puis soustrais $c du résultat !",
                    choices = numericChoices(total, 0, 12),
                    correctChoiceId = "num_$total",
                    correctAnswerText = total.toString(),
                    countA = a,
                    countB = b,
                    countC = c,
                    op1 = "-",
                    op2 = "-"
                )
            }
            else -> {
                val a = (5..10).random()
                val b = (1..4).random()
                val c = (1..4).random()
                val total = a - b + c
                val q = "Dans le bus il y a $a personnes. $b descendent, puis $c montent. Calcule : $a - $b + $c = ?"
                MathExercise(
                    id = "ch9_$idx",
                    chapterId = "ch_9",
                    chapterNumber = 9,
                    lessonId = "9-3",
                    format = ExerciseFormat.THREE_NUMBERS_STEP,
                    questionFr = q,
                    spokenPromptFr = "Calcule de gauche à droite : $a moins $b plus $c",
                    hintFr = "D'abord $a - $b = ${a - b}, puis additionne $c au résultat !",
                    choices = numericChoices(total, 0, 15),
                    correctChoiceId = "num_$total",
                    correctAnswerText = total.toString(),
                    countA = a,
                    countB = b,
                    countC = c,
                    op1 = "-",
                    op2 = "+"
                )
            }
        }
    }
}
