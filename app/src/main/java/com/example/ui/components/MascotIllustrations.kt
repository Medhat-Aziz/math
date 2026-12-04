package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.VisualKind
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MascotBadge(
    mascotName: String,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    Canvas(modifier = modifier.size(size)) {
        when (mascotName) {
            "Intelligent" -> drawCatMascot()
            "Doué" -> drawDogMascot()
            else -> drawRoosterMascot()
        }
    }
}

private fun DrawScope.drawCatMascot() {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.56f
    val r = w * 0.36f

    // Ears
    val leftEar = Path().apply {
        moveTo(cx - r * 0.78f, cy - r * 0.35f)
        lineTo(cx - r * 0.85f, cy - r * 1.15f)
        lineTo(cx - r * 0.2f, cy - r * 0.8f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(cx + r * 0.78f, cy - r * 0.35f)
        lineTo(cx + r * 0.85f, cy - r * 1.15f)
        lineTo(cx + r * 0.2f, cy - r * 0.8f)
        close()
    }
    drawPath(leftEar, Color(0xFFFFCA28))
    drawPath(rightEar, Color(0xFFFFCA28))
    drawPath(leftEar, Color(0xFF4E342E), style = Stroke(width = w * 0.04f))
    drawPath(rightEar, Color(0xFF4E342E), style = Stroke(width = w * 0.04f))

    // Head
    drawCircle(Color(0xFFFFD54F), radius = r, center = Offset(cx, cy))
    drawCircle(Color(0xFF4E342E), radius = r, center = Offset(cx, cy), style = Stroke(width = w * 0.04f))

    // Forehead stripes
    for (dx in listOf(-0.18f, 0f, 0.18f)) {
        drawLine(
            Color(0xFFE65100),
            Offset(cx + r * dx, cy - r * 0.88f),
            Offset(cx + r * dx, cy - r * 0.55f),
            strokeWidth = w * 0.045f,
            cap = StrokeCap.Round
        )
    }

    // Eyes
    drawCircle(Color(0xFF1E293B), radius = r * 0.13f, center = Offset(cx - r * 0.35f, cy - r * 0.05f))
    drawCircle(Color(0xFF1E293B), radius = r * 0.13f, center = Offset(cx + r * 0.35f, cy - r * 0.05f))
    drawCircle(Color.White, radius = r * 0.05f, center = Offset(cx - r * 0.38f, cy - r * 0.09f))
    drawCircle(Color.White, radius = r * 0.05f, center = Offset(cx + r * 0.32f, cy - r * 0.09f))

    // Nose
    drawCircle(Color(0xFFFF7043), radius = r * 0.09f, center = Offset(cx, cy + r * 0.18f))
    // Pink star clip
    drawCircle(Color(0xFFEC407A), radius = r * 0.14f, center = Offset(cx - r * 0.78f, cy - r * 0.52f))
}

private fun DrawScope.drawDogMascot() {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.55f
    val r = w * 0.36f

    // Floppy ears
    drawRoundRect(
        color = Color(0xFF6D4C41),
        topLeft = Offset(cx - r * 1.15f, cy - r * 0.55f),
        size = Size(r * 0.48f, r * 1.05f),
        cornerRadius = CornerRadius(r * 0.24f, r * 0.24f)
    )
    drawRoundRect(
        color = Color(0xFF6D4C41),
        topLeft = Offset(cx + r * 0.67f, cy - r * 0.55f),
        size = Size(r * 0.48f, r * 1.05f),
        cornerRadius = CornerRadius(r * 0.24f, r * 0.24f)
    )

    // Head
    drawCircle(Color(0xFF8D6E63), radius = r, center = Offset(cx, cy))
    drawCircle(Color(0xFF3E2723), radius = r, center = Offset(cx, cy), style = Stroke(width = w * 0.04f))

    // White blaze
    drawOval(
        Color.White,
        topLeft = Offset(cx - r * 0.18f, cy - r * 0.75f),
        size = Size(r * 0.36f, r * 0.9f)
    )
    // Muzzle
    drawOval(
        Color.White,
        topLeft = Offset(cx - r * 0.45f, cy + r * 0.05f),
        size = Size(r * 0.9f, r * 0.62f)
    )
    // Eyes
    drawCircle(Color(0xFF1E293B), radius = r * 0.13f, center = Offset(cx - r * 0.35f, cy - r * 0.1f))
    drawCircle(Color(0xFF1E293B), radius = r * 0.13f, center = Offset(cx + r * 0.35f, cy - r * 0.1f))
    drawCircle(Color.White, radius = r * 0.05f, center = Offset(cx - r * 0.38f, cy - r * 0.14f))
    drawCircle(Color.White, radius = r * 0.05f, center = Offset(cx + r * 0.32f, cy - r * 0.14f))
    // Nose
    drawOval(
        Color(0xFF212121),
        topLeft = Offset(cx - r * 0.15f, cy + r * 0.14f),
        size = Size(r * 0.3f, r * 0.2f)
    )
}

private fun DrawScope.drawRoosterMascot() {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.58f
    val r = w * 0.34f

    // Red comb
    drawCircle(Color(0xFFE53935), radius = r * 0.28f, center = Offset(cx - r * 0.2f, cy - r * 0.95f))
    drawCircle(Color(0xFFE53935), radius = r * 0.32f, center = Offset(cx + r * 0.1f, cy - r * 1.02f))
    drawCircle(Color(0xFFE53935), radius = r * 0.24f, center = Offset(cx + r * 0.38f, cy - r * 0.85f))

    // Head
    drawCircle(Color.White, radius = r, center = Offset(cx, cy))
    drawCircle(Color(0xFF334155), radius = r, center = Offset(cx, cy), style = Stroke(width = w * 0.045f))

    // Eyes
    drawCircle(Color(0xFF1E293B), radius = r * 0.13f, center = Offset(cx - r * 0.34f, cy - r * 0.12f))
    drawCircle(Color(0xFF1E293B), radius = r * 0.13f, center = Offset(cx + r * 0.34f, cy - r * 0.12f))
    drawCircle(Color.White, radius = r * 0.05f, center = Offset(cx - r * 0.37f, cy - r * 0.16f))
    drawCircle(Color.White, radius = r * 0.05f, center = Offset(cx + r * 0.31f, cy - r * 0.16f))

    // Beak
    val beak = Path().apply {
        moveTo(cx - r * 0.22f, cy + r * 0.12f)
        lineTo(cx + r * 0.22f, cy + r * 0.12f)
        lineTo(cx, cy + r * 0.48f)
        close()
    }
    drawPath(beak, Color(0xFFFFB300))
    drawPath(beak, Color(0xFF334155), style = Stroke(width = w * 0.03f))
}

@Composable
fun VisualObjectIcon(
    kind: VisualKind,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    crossedOut: Boolean = false,
    tintOverride: Color? = null
) {
    Canvas(modifier = modifier.size(size)) {
        when (kind) {
            VisualKind.CAT -> drawCatMascot()
            VisualKind.DOG -> drawDogMascot()
            VisualKind.FROG -> drawFrog()
            VisualKind.APPLE -> drawApple(tintOverride ?: Color(0xFFE53935))
            VisualKind.ORANGE -> drawOrange(tintOverride ?: Color(0xFFFB8C00))
            VisualKind.BALLOON -> drawBalloon(tintOverride ?: Color(0xFFEC407A))
            VisualKind.FLOWER -> drawFlower(tintOverride ?: Color(0xFFF06292))
            VisualKind.FISH -> drawFish(tintOverride ?: Color(0xFFFB8C00))
            VisualKind.BUTTERFLY -> drawButterfly(tintOverride ?: Color(0xFF29B6F6))
            VisualKind.CAR -> drawCar(tintOverride ?: Color(0xFF43A047))
            VisualKind.STAR -> drawStarShape(tintOverride ?: Color(0xFFFBC02D))
            VisualKind.CIRCLE -> drawCircle(tintOverride ?: Color(0xFF1E88E5), radius = this.size.minDimension * 0.38f)
            VisualKind.TRIANGLE -> drawTriangleShape(tintOverride ?: Color(0xFF2E9E5B))
            VisualKind.SQUARE -> drawRoundRect(
                color = tintOverride ?: Color(0xFFE53935),
                topLeft = Offset(this.size.width * 0.14f, this.size.height * 0.14f),
                size = Size(this.size.width * 0.72f, this.size.height * 0.72f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
        if (crossedOut) {
            drawLine(
                color = Color(0xFFB71C1C),
                start = Offset(this.size.width * 0.12f, this.size.height * 0.12f),
                end = Offset(this.size.width * 0.88f, this.size.height * 0.88f),
                strokeWidth = this.size.minDimension * 0.11f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFB71C1C),
                start = Offset(this.size.width * 0.88f, this.size.height * 0.12f),
                end = Offset(this.size.width * 0.12f, this.size.height * 0.88f),
                strokeWidth = this.size.minDimension * 0.11f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawFrog() {
    val cx = size.width / 2f
    val cy = size.height * 0.56f
    val r = size.minDimension * 0.34f
    drawCircle(Color(0xFF66BB6A), radius = r * 0.35f, center = Offset(cx - r * 0.55f, cy - r * 0.7f))
    drawCircle(Color(0xFF66BB6A), radius = r * 0.35f, center = Offset(cx + r * 0.55f, cy - r * 0.7f))
    drawCircle(Color.White, radius = r * 0.22f, center = Offset(cx - r * 0.55f, cy - r * 0.7f))
    drawCircle(Color.White, radius = r * 0.22f, center = Offset(cx + r * 0.55f, cy - r * 0.7f))
    drawCircle(Color(0xFF1E293B), radius = r * 0.11f, center = Offset(cx - r * 0.55f, cy - r * 0.7f))
    drawCircle(Color(0xFF1E293B), radius = r * 0.11f, center = Offset(cx + r * 0.55f, cy - r * 0.7f))
    drawOval(Color(0xFF66BB6A), topLeft = Offset(cx - r, cy - r * 0.7f), size = Size(r * 2f, r * 1.45f))
    drawArc(
        Color(0xFF1B5E20),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.55f, cy - r * 0.2f),
        size = Size(r * 1.1f, r * 0.7f),
        style = Stroke(width = size.minDimension * 0.05f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawApple(color: Color) {
    val cx = size.width / 2f
    val cy = size.height * 0.56f
    val r = size.minDimension * 0.34f
    drawLine(Color(0xFF5D4037), Offset(cx, cy - r * 0.8f), Offset(cx + r * 0.15f, cy - r * 1.25f), strokeWidth = size.minDimension * 0.07f, cap = StrokeCap.Round)
    drawOval(Color(0xFF43A047), topLeft = Offset(cx + r * 0.08f, cy - r * 1.2f), size = Size(r * 0.55f, r * 0.3f))
    drawCircle(color, radius = r, center = Offset(cx, cy))
    drawCircle(Color(0x55FFFFFF), radius = r * 0.22f, center = Offset(cx - r * 0.35f, cy - r * 0.35f))
}

private fun DrawScope.drawOrange(color: Color) {
    val cx = size.width / 2f
    val cy = size.height * 0.54f
    val r = size.minDimension * 0.35f
    drawCircle(color, radius = r, center = Offset(cx, cy))
    drawOval(Color(0xFF43A047), topLeft = Offset(cx - r * 0.15f, cy - r * 1.22f), size = Size(r * 0.5f, r * 0.28f))
    drawCircle(Color(0x55FFFFFF), radius = r * 0.18f, center = Offset(cx - r * 0.35f, cy - r * 0.3f))
}

private fun DrawScope.drawBalloon(color: Color) {
    val cx = size.width / 2f
    val cy = size.height * 0.4f
    val rx = size.width * 0.28f
    val ry = size.height * 0.33f
    drawOval(color, topLeft = Offset(cx - rx, cy - ry), size = Size(rx * 2f, ry * 2f))
    drawCircle(Color(0x55FFFFFF), radius = rx * 0.24f, center = Offset(cx - rx * 0.35f, cy - ry * 0.35f))
    drawLine(Color(0xFF64748B), Offset(cx, cy + ry), Offset(cx, size.height * 0.94f), strokeWidth = size.minDimension * 0.045f)
}

private fun DrawScope.drawFlower(color: Color) {
    val cx = size.width / 2f
    val cy = size.height * 0.42f
    val r = size.minDimension * 0.16f
    drawLine(Color(0xFF43A047), Offset(cx, cy), Offset(cx, size.height * 0.92f), strokeWidth = size.minDimension * 0.08f, cap = StrokeCap.Round)
    for (i in 0 until 6) {
        val angle = (i * 60.0) * Math.PI / 180.0
        val px = cx + (r * 1.25f) * cos(angle).toFloat()
        val py = cy + (r * 1.25f) * sin(angle).toFloat()
        drawCircle(color, radius = r, center = Offset(px, py))
    }
    drawCircle(Color(0xFFFFD54F), radius = r * 0.85f, center = Offset(cx, cy))
}

private fun DrawScope.drawFish(color: Color) {
    val cx = size.width * 0.54f
    val cy = size.height * 0.5f
    val rx = size.width * 0.3f
    val ry = size.height * 0.24f
    val tail = Path().apply {
        moveTo(cx - rx * 0.8f, cy)
        lineTo(size.width * 0.08f, cy - ry)
        lineTo(size.width * 0.08f, cy + ry)
        close()
    }
    drawPath(tail, color)
    drawOval(color, topLeft = Offset(cx - rx, cy - ry), size = Size(rx * 2f, ry * 2f))
    drawCircle(Color.White, radius = ry * 0.25f, center = Offset(cx + rx * 0.48f, cy - ry * 0.2f))
    drawCircle(Color(0xFF1E293B), radius = ry * 0.13f, center = Offset(cx + rx * 0.52f, cy - ry * 0.2f))
}

private fun DrawScope.drawButterfly(color: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.23f
    drawCircle(color, radius = r, center = Offset(cx - r * 0.85f, cy - r * 0.55f))
    drawCircle(color, radius = r, center = Offset(cx + r * 0.85f, cy - r * 0.55f))
    drawCircle(color.copy(alpha = 0.85f), radius = r * 0.8f, center = Offset(cx - r * 0.75f, cy + r * 0.65f))
    drawCircle(color.copy(alpha = 0.85f), radius = r * 0.8f, center = Offset(cx + r * 0.75f, cy + r * 0.65f))
    drawRoundRect(
        Color(0xFF334155),
        topLeft = Offset(cx - r * 0.22f, cy - r * 1.1f),
        size = Size(r * 0.44f, r * 2.2f),
        cornerRadius = CornerRadius(r * 0.22f, r * 0.22f)
    )
}

private fun DrawScope.drawCar(color: Color) {
    val w = size.width
    val h = size.height
    drawRoundRect(color, topLeft = Offset(w * 0.22f, h * 0.28f), size = Size(w * 0.52f, h * 0.28f), cornerRadius = CornerRadius(10f, 10f))
    drawRoundRect(color, topLeft = Offset(w * 0.08f, h * 0.44f), size = Size(w * 0.84f, h * 0.28f), cornerRadius = CornerRadius(12f, 12f))
    drawCircle(Color(0xFF1E293B), radius = w * 0.1f, center = Offset(w * 0.28f, h * 0.74f))
    drawCircle(Color(0xFF1E293B), radius = w * 0.1f, center = Offset(w * 0.72f, h * 0.74f))
}

private fun DrawScope.drawStarShape(color: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val outer = size.minDimension * 0.42f
    val inner = outer * 0.45f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outer else inner
        val angle = (-90.0 + i * 36.0) * Math.PI / 180.0
        val x = cx + r * cos(angle).toFloat()
        val y = cy + r * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawTriangleShape(color: Color) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w / 2f, h * 0.14f)
        lineTo(w * 0.86f, h * 0.84f)
        lineTo(w * 0.14f, h * 0.84f)
        close()
    }
    drawPath(path, color)
}
