package com.example.tok9771.ui

import androidx.compose.foundation.shape.RoundedCornerShape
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

/**
 * Lumen palette: a deep, low-glare night canvas with a periwinkle → teal accent.
 * The old names are kept so existing screens keep compiling while the whole app
 * moves to the softer, more premium look.
 */
object TokPalette {
    val Cyan = Color(0xFF7DD3FC)
    val Ice = Color(0xFFBAE6FD)
    val Violet = Color(0xFFA78BFA)
    val Magenta = Color(0xFFD8B4FE)
    val Green = Color(0xFF34D399)
    val Amber = Color(0xFFFBBF24)
    val Pink = Color(0xFFFB7185)
    val Void = Color(0xFF070A10)
    val Panel = Color(0xFF0E141D)
    val PanelTop = Color(0xFF141C28)

    /** Primary brand accents. */
    val Indigo = Color(0xFF8B9DFF)
    val Teal = Color(0xFF5EEAD4)
}

/** Primary gradient used for buttons, active states and key highlights. */
fun neonBrush(): Brush = Brush.linearGradient(listOf(TokPalette.Indigo, TokPalette.Teal))

/** Slightly richer gradient for large primary actions. */
fun energyBrush(): Brush = Brush.linearGradient(
    listOf(TokPalette.Indigo, TokPalette.Cyan, TokPalette.Teal)
)

/** Airy wordmark gradient. */
fun brandBrush(): Brush = Brush.linearGradient(
    listOf(Color(0xFFB6C1FF), TokPalette.Cyan, TokPalette.Teal)
)

/** Soft halo used behind the logo and key numbers. */
fun haloBrush(color: Color): Brush = Brush.radialGradient(
    colors = listOf(color.copy(alpha = 0.30f), color.copy(alpha = 0.10f), Color.Transparent)
)

private val LumenColors = darkColorScheme(
    primary = TokPalette.Indigo,
    onPrimary = Color(0xFF0A1024),
    primaryContainer = Color(0xFF1D2A55),
    onPrimaryContainer = Color(0xFFDDE4FF),
    secondary = TokPalette.Teal,
    onSecondary = Color(0xFF04231F),
    secondaryContainer = Color(0xFF0E3B37),
    onSecondaryContainer = Color(0xFFB8FFF4),
    tertiary = TokPalette.Amber,
    onTertiary = Color(0xFF2A1D00),
    tertiaryContainer = Color(0xFF3D2E07),
    onTertiaryContainer = Color(0xFFFFE7A8),
    error = TokPalette.Pink,
    onError = Color(0xFF3A0715),
    errorContainer = Color(0xFF4A1622),
    onErrorContainer = Color(0xFFFFD9DF),
    background = TokPalette.Void,
    onBackground = Color(0xFFE9EEF7),
    surface = Color(0xFF0B1119),
    onSurface = Color(0xFFE4EAF3),
    surfaceVariant = Color(0xFF151D29),
    onSurfaceVariant = Color(0xFF93A1B5),
    outline = Color(0xFF2B3747),
    outlineVariant = Color(0xFF1B2532),
    surfaceDim = Color(0xFF070A10),
    surfaceBright = Color(0xFF202B3B),
    surfaceContainerLowest = Color(0xFF060910),
    surfaceContainerLow = Color(0xFF090F17),
    surfaceContainer = Color(0xFF0E141D),
    surfaceContainerHigh = Color(0xFF131B26),
    surfaceContainerHighest = Color(0xFF18212E),
    inverseSurface = Color(0xFFE4EAF3),
    inverseOnSurface = Color(0xFF0E141D),
    inversePrimary = Color(0xFF3F51B5)
)

private val LumenShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val LumenTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp
        ),
        headlineSmall = base.headlineSmall.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp
        ),
        titleLarge = base.titleLarge.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp
        ),
        titleMedium = base.titleMedium.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold
        ),
        titleSmall = base.titleSmall.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold
        ),
        bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.SansSerif),
        bodyMedium = base.bodyMedium.copy(fontFamily = FontFamily.SansSerif),
        bodySmall = base.bodySmall.copy(fontFamily = FontFamily.SansSerif),
        labelLarge = base.labelLarge.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp
        ),
        labelMedium = base.labelMedium.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.2.sp
        ),
        labelSmall = base.labelSmall.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.3.sp
        )
    )
}

/** The app is intentionally dark-only to keep the night dashboard consistent. */
@Composable
fun TokTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LumenColors,
        typography = LumenTypography,
        shapes = LumenShapes,
        content = content
    )
}
