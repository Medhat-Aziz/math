package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = SkySoft,
    onPrimaryContainer = CobaltDark,
    secondary = SunshineGold,
    onSecondary = ChalkInk,
    secondaryContainer = SunshineLight,
    onSecondaryContainer = SunshineDeep,
    tertiary = MintGreen,
    onTertiary = Color.White,
    tertiaryContainer = MintLight,
    onTertiaryContainer = Color(0xFF14532D),
    error = CoralRed,
    onError = Color.White,
    errorContainer = CoralLight,
    onErrorContainer = Color(0xFF7F1D1D),
    background = WarmCream,
    onBackground = ChalkInk,
    surface = PaperWhite,
    onSurface = ChalkInk,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = SlateMuted,
    outline = SoftBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = DarkSurface,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = SkySoft,
    secondary = SunshineGold,
    onSecondary = DarkSurface,
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = SunshineLight,
    tertiary = Color(0xFF4ADE80),
    onTertiary = DarkSurface,
    background = DarkSurface,
    onBackground = DarkInk,
    surface = DarkCard,
    onSurface = DarkInk
)

val MathsShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun Maths1reTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MathsTypography,
        shapes = MathsShapes,
        content = content
    )
}
