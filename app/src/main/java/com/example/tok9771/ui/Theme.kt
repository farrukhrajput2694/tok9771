package com.example.tok9771.ui

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Neon palette shared by the custom surfaces (MaterialTheme keeps semantic roles). */
object TokPalette {
    val Cyan = Color(0xFF00E5FF)
    val Ice = Color(0xFF8BF3FF)
    val Violet = Color(0xFF8A5CFF)
    val Magenta = Color(0xFFC34DFF)
    val Green = Color(0xFF00FFA3)
    val Amber = Color(0xFFFFC857)
    val Pink = Color(0xFFFF4D6D)
    val Void = Color(0xFF05070D)
    val Panel = Color(0xFF0A111A)
    val PanelTop = Color(0xFF0C1A28)
}

fun neonBrush(): Brush = Brush.linearGradient(listOf(TokPalette.Cyan, TokPalette.Violet))

fun energyBrush(): Brush =
    Brush.linearGradient(listOf(TokPalette.Green, TokPalette.Cyan, TokPalette.Violet))

fun brandBrush(): Brush =
    Brush.linearGradient(listOf(TokPalette.Cyan, TokPalette.Ice, TokPalette.Violet))

/** Soft halo used behind the logo and key numbers. */
fun haloBrush(color: Color): Brush = Brush.radialGradient(
    colors = listOf(color.copy(alpha = 0.35f), color.copy(alpha = 0.12f), Color.Transparent)
)

private val FuturisticColors = darkColorScheme(
    primary = TokPalette.Cyan,
    onPrimary = Color(0xFF00161C),
    primaryContainer = Color(0xFF06323B),
    onPrimaryContainer = Color(0xFFA6F7FF),
    secondary = TokPalette.Violet,
    onSecondary = Color(0xFF170033),
    secondaryContainer = Color(0xFF241443),
    onSecondaryContainer = Color(0xFFE0D2FF),
    tertiary = TokPalette.Green,
    onTertiary = Color(0xFF00190F),
    tertiaryContainer = Color(0xFF033528),
    onTertiaryContainer = Color(0xFF8CFFD0),
    error = TokPalette.Pink,
    onError = Color(0xFF3A0010),
    errorContainer = Color(0xFF3A0A16),
    onErrorContainer = Color(0xFFFFD9E0),
    background = TokPalette.Void,
    onBackground = Color(0xFFE6F7FF),
    surface = Color(0xFF070B12),
    onSurface = Color(0xFFDCEFFF),
    surfaceVariant = Color(0xFF121C28),
    onSurfaceVariant = Color(0xFF8FA6B8),
    outline = Color(0xFF2A3F52),
    outlineVariant = Color(0xFF16232F),
    surfaceDim = Color(0xFF05070D),
    surfaceBright = Color(0xFF1A2432),
    surfaceContainerLowest = Color(0xFF04060A),
    surfaceContainerLow = Color(0xFF080D15),
    surfaceContainer = Color(0xFF0A111A),
    surfaceContainerHigh = Color(0xFF0D1621),
    surfaceContainerHighest = Color(0xFF111C29),
    inverseSurface = Color(0xFFDCEFFF),
    inverseOnSurface = Color(0xFF0A111A),
    inversePrimary = Color(0xFF006874)
)

private val FuturisticShapes = Shapes(
    extraSmall = CutCornerShape(4.dp),
    small = CutCornerShape(8.dp),
    medium = CutCornerShape(14.dp),
    large = CutCornerShape(20.dp),
    extraLarge = CutCornerShape(28.dp)
)

private val FuturisticTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        ),
        headlineSmall = base.headlineSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        ),
        titleLarge = base.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        ),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp
        ),
        labelMedium = base.labelMedium.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp
        ),
        labelSmall = base.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.4.sp
        )
    )
}

/** The app is intentionally dark-only to keep the HUD/neon look consistent. */
@Composable
fun TokTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FuturisticColors,
        typography = FuturisticTypography,
        shapes = FuturisticShapes,
        content = content
    )
}
