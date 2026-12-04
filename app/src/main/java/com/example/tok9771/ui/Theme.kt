package com.example.tok9771.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * "Mist" palette: a bright, hazy blue canvas with frosted glass surfaces and a
 * cyan → teal accent. Dark names are kept so older screens keep compiling.
 */
object TokPalette {
    // Readable accents for text and small icons on light glass.
    val Cyan = Color(0xFF0E93B4)
    val Ice = Color(0xFF6FD8EC)
    val Violet = Color(0xFF5B6FD6)
    val Magenta = Color(0xFFA45BD6)
    val Green = Color(0xFF0E9570)
    val Amber = Color(0xFFBE7607)
    val Pink = Color(0xFFD24D66)

    // Deep ink used for dark brand tiles and terminal-style blocks.
    val Void = Color(0xFF0A1C2B)
    val Panel = Color(0xFFF5FBFF)
    val PanelTop = Color(0xFFEAF4FC)

    // Primary brand accents.
    val Indigo = Color(0xFF2F7FE0)
    val Teal = Color(0xFF0E9A92)
    val Blue = Color(0xFF2C8FD4)

    // Text + chrome.
    val Ink = Color(0xFF102A3C)
    val InkSoft = Color(0xFF3A5870)
    val Muted = Color(0xFF5E7C92)
    val GlassEdge = Color(0xB3FFFFFF)
}

/** Primary gradient used for indicators, active states and key highlights. */
fun neonBrush(): Brush = Brush.linearGradient(listOf(TokPalette.Blue, TokPalette.Teal))

/** Rich gradient for large primary actions. */
fun energyBrush(): Brush = Brush.linearGradient(
    listOf(Color(0xFF2E8FD4), Color(0xFF119FBE), Color(0xFF0D9A92))
)

/** Airy wordmark gradient. */
fun brandBrush(): Brush = Brush.linearGradient(
    listOf(Color(0xFF2E8FD4), Color(0xFF10B6C8), Color(0xFF0D9A92))
)

/** Frosted panel fill used by every card and the floating navigation bar. */
fun glassBrush(): Brush = Brush.verticalGradient(
    listOf(Color(0xF2FFFFFF), Color(0xE6ECF5FC))
)

/** Soft halo used behind the logo and key numbers. */
fun haloBrush(color: Color): Brush = Brush.radialGradient(
    colors = listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0.09f), Color.Transparent)
)

private val MistColors = lightColorScheme(
    primary = Color(0xFF0B7F9E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3EDF6),
    onPrimaryContainer = Color(0xFF084B60),
    secondary = Color(0xFF0E8F7F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD2F0EB),
    onSecondaryContainer = Color(0xFF07473F),
    tertiary = Color(0xFFB46A00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFBE9CC),
    onTertiaryContainer = Color(0xFF583700),
    error = Color(0xFFC23B52),
    onError = Color.White,
    errorContainer = Color(0xFFFADCE1),
    onErrorContainer = Color(0xFF5E1220),
    background = Color(0xFFEAF4FC),
    onBackground = TokPalette.Ink,
    surface = Color(0xFFF7FCFF),
    onSurface = TokPalette.Ink,
    surfaceVariant = Color(0xFFDCEAF4),
    onSurfaceVariant = TokPalette.InkSoft,
    outline = Color(0xFF8FA9BD),
    outlineVariant = Color(0xFFC4D7E4),
    surfaceDim = Color(0xFFC7DBEA),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FCFF),
    surfaceContainer = Color(0xFFF0F8FE),
    surfaceContainerHigh = Color(0xFFE7F1F9),
    surfaceContainerHighest = Color(0xFFDDEBF5),
    inverseSurface = TokPalette.Ink,
    inverseOnSurface = Color(0xFFEAF4FC),
    inversePrimary = Color(0xFF6FD8EC)
)

private val MistShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

private val MistTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 44.sp,
            lineHeight = 48.sp,
            letterSpacing = (-1.2).sp
        ),
        headlineSmall = base.headlineSmall.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            letterSpacing = (-0.4).sp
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
            letterSpacing = 0.5.sp
        )
    )
}

/** Bright, glassy theme with dark ink text for comfortable daytime reading. */
@Composable
fun TokTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MistColors,
        typography = MistTypography,
        shapes = MistShapes,
        content = content
    )
}
