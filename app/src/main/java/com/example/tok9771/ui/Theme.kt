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
    val Cyan = Color(0xFF0B7E97)
    val Ice = Color(0xFF6FD8EC)
    val Violet = Color(0xFF5B6FD6)
    val Magenta = Color(0xFFA45BD6)
    val Green = Color(0xFF0C8A66)
    val Amber = Color(0xFFB06E00)
    val Pink = Color(0xFFC9475F)

    // Deep ink used for dark brand tiles and terminal-style blocks.
    val Void = Color(0xFF081B28)
    val Panel = Color(0xFFF4FAFE)
    val PanelTop = Color(0xFFE6F2FA)

    // Primary brand accents.
    val Indigo = Color(0xFF2E7FD6)
    val Teal = Color(0xFF0E8F86)
    val Blue = Color(0xFF2A8FD1)

    // Text + chrome.
    val Ink = Color(0xFF0A2231)
    val InkSoft = Color(0xFF33526A)
    val Muted = Color(0xFF587387)
    val GlassEdge = Color(0xCCFFFFFF)

    // Misty canvas tones sampled from the reference artwork.
    val SkyHigh = Color(0xFF6E93B0)
    val SkyMid = Color(0xFFAFC9DC)
    val SkyGlow = Color(0xFFDCEBF6)
    val SkyLow = Color(0xFF8FADC4)
    val SkyDeep = Color(0xFF6B8AA3)
}

/** Primary gradient used for indicators, active states and key highlights. */
fun neonBrush(): Brush = Brush.linearGradient(listOf(TokPalette.Blue, TokPalette.Teal))

/** Rich gradient for large primary actions. */
fun energyBrush(): Brush = Brush.linearGradient(
    listOf(Color(0xFF3FB3E6), Color(0xFF22C6CE), Color(0xFF14AF9C))
)

/** Airy wordmark gradient. */
fun brandBrush(): Brush = Brush.linearGradient(
    listOf(Color(0xFF2E8FD4), Color(0xFF12B7C9), Color(0xFF0D9A92))
)

/** Frosted panel fill used by every card. Kept translucent so the misty canvas reads through. */
fun glassBrush(): Brush = Brush.verticalGradient(
    listOf(Color(0x4DF6FBFF), Color(0x3DE4F0FA))
)

/** Translucent slate glass used by the floating navigation bar. */
fun navGlassBrush(): Brush = Brush.verticalGradient(
    listOf(Color(0x6B263A49), Color(0x7A162231))
)

/** Soft halo used behind the logo and key numbers. */
fun haloBrush(color: Color): Brush = Brush.radialGradient(
    colors = listOf(color.copy(alpha = 0.30f), color.copy(alpha = 0.10f), Color.Transparent)
)

private val MistColors = lightColorScheme(
    primary = Color(0xFF0B7E97),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFEAF2),
    onPrimaryContainer = Color(0xFF06485A),
    secondary = Color(0xFF0D8D80),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCEDE8),
    onSecondaryContainer = Color(0xFF06463F),
    tertiary = Color(0xFFAE6A00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF9E7C8),
    onTertiaryContainer = Color(0xFF563500),
    error = Color(0xFFBE3A50),
    onError = Color.White,
    errorContainer = Color(0xFFF8D9DF),
    onErrorContainer = Color(0xFF5C1120),
    background = Color(0xFFCFE1EE),
    onBackground = TokPalette.Ink,
    surface = Color(0xFFF4FAFE),
    onSurface = TokPalette.Ink,
    surfaceVariant = Color(0xFFDCEAF4),
    onSurfaceVariant = TokPalette.InkSoft,
    outline = Color(0xFF7F9BB0),
    outlineVariant = Color(0xFFBCCFDD),
    surfaceDim = Color(0xFFC2D7E6),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6FBFE),
    surfaceContainer = Color(0xFFEDF6FC),
    surfaceContainerHigh = Color(0xFFE3EFF8),
    surfaceContainerHighest = Color(0xFFD9E9F3),
    inverseSurface = TokPalette.Ink,
    inverseOnSurface = Color(0xFFE8F3FB),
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
