package com.example.tok9771.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.tok9771.R
import java.time.Duration
import java.time.LocalDate

private val cardShape = RoundedCornerShape(26.dp)
private val buttonShape = RoundedCornerShape(18.dp)

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 3.dp, height = 16.dp)
                .background(neonBrush(), RoundedCornerShape(2.dp))
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun StatusDot(ok: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(9.dp)
            .background(
                if (ok) TokPalette.Green else MaterialTheme.colorScheme.error,
                CircleShape
            )
    )
}

@Composable
fun PulseDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 7.dp
) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse-alpha"
    )
    Box(
        modifier
            .size(size)
            .background(color.copy(alpha = 0.25f * alpha + 0.15f), CircleShape)
            .padding(2.dp)
            .background(color.copy(alpha = alpha), CircleShape)
    )
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.12f),
        contentColor = color,
        border = BorderStroke(1.dp, color.copy(alpha = 0.32f))
    ) {
        Row(
            Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PulseDot(color = color, size = 6.dp)
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }
    }
}

/**
 * Bright, hazy canvas inspired by morning mist: a soft blue sky, cyan light
 * bleeding in from the top right, and a cooler deep-blue base behind the nav.
 * Very low contrast so the glass cards and navy text stay crisp.
 */
@Composable
fun FuturisticBackground(content: @Composable () -> Unit) {
    val transition = rememberInfiniteTransition(label = "backdrop")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(26_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "backdrop-drift"
    )
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFF6E93B0),
                    0.10f to Color(0xFF86A7C0),
                    0.30f to Color(0xFFBDD6E7),
                    0.50f to Color(0xFFDCEBF6),
                    0.64f to Color(0xFFCFE2EF),
                    0.82f to Color(0xFF9CB8CD),
                    1f to Color(0xFF6B8AA3)
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            // Luminous mist filling the middle of the canvas.
            val mistCenter = Offset(
                size.width * (0.40f + 0.05f * drift),
                size.height * 0.50f
            )
            val mistRadius = size.width * 1.05f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xCCF4FBFF), Color(0x66E4F2FB), Color.Transparent),
                    center = mistCenter,
                    radius = mistRadius
                ),
                radius = mistRadius,
                center = mistCenter
            )

            // Milk-white glow in the upper left keeps the header airy.
            val whiteCenter = Offset(
                size.width * (0.10f + 0.04f * drift),
                size.height * 0.04f
            )
            val whiteRadius = size.width * 0.92f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x99FFFFFF), Color(0x2EFFFFFF), Color.Transparent),
                    center = whiteCenter,
                    radius = whiteRadius
                ),
                radius = whiteRadius,
                center = whiteCenter
            )

            // Cyan sunlight behind the status pill.
            val cyanCenter = Offset(
                size.width * (0.95f - 0.07f * drift),
                size.height * (0.15f + 0.04f * drift)
            )
            val cyanRadius = size.width * 0.82f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x7045D8EE), Color(0x1F45D8EE), Color.Transparent),
                    center = cyanCenter,
                    radius = cyanRadius
                ),
                radius = cyanRadius,
                center = cyanCenter
            )

            // Teal haze drifting through the middle of the page.
            val tealCenter = Offset(
                size.width * (0.16f + 0.12f * drift),
                size.height * (0.55f + 0.08f * drift)
            )
            val tealRadius = size.width * 0.92f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x4212B3AA), Color(0x1412B3AA), Color.Transparent),
                    center = tealCenter,
                    radius = tealRadius
                ),
                radius = tealRadius,
                center = tealCenter
            )

            // Warm dusk glow on the right edge, echoing the artwork's peach undertone.
            val warmCenter = Offset(
                size.width * 1.02f,
                size.height * (0.50f + 0.04f * drift)
            )
            val warmRadius = size.width * 0.72f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x30D89A72), Color(0x12D89A72), Color.Transparent),
                    center = warmCenter,
                    radius = warmRadius
                ),
                radius = warmRadius,
                center = warmCenter
            )

            // Deep blue anchor at the bottom so the dark nav bar floats.
            val blueCenter = Offset(
                size.width * 0.88f,
                size.height * 1.02f
            )
            val blueRadius = size.width * 0.78f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x66305C86), Color(0x1F305C86), Color.Transparent),
                    center = blueCenter,
                    radius = blueRadius
                ),
                radius = blueRadius,
                center = blueCenter
            )
        }

        // Soft diagonal sheen across the top, like light through a window.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0x33FFFFFF),
                            Color(0x0DFFFFFF),
                            Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(1200f, 900f)
                    )
                )
        )

        // Faint cool vignette so the white cards never wash into the sky.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x1AFFFFFF),
                        0.55f to Color.Transparent,
                        0.88f to Color(0x14102738),
                        1f to Color(0x33102738)
                    )
                )
        )
        content()
    }
}

/** Optional subtle corner accent. The new cards do not need it, but it stays available. */
@Composable
fun HudCorners(
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Canvas(modifier) {
        val inset = 10.dp.toPx()
        val length = 14.dp.toPx()
        val stroke = 1.2.dp.toPx()
        val right = size.width - inset
        val bottom = size.height - inset
        val tint = color.copy(alpha = 0.32f)

        drawLine(tint, Offset(inset, inset + length), Offset(inset, inset), stroke)
        drawLine(tint, Offset(inset, inset), Offset(inset + length, inset), stroke)
        drawLine(tint, Offset(right - length, bottom), Offset(right, bottom), stroke)
        drawLine(tint, Offset(right, bottom), Offset(right, bottom - length), stroke)
    }
}

@Composable
fun NeonProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "bar-progress"
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f))
    ) {
        Box(
            Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(energyBrush())
        )
    }
}

/** Circular gauge used beside the countdown. */
@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "ring-progress"
    )
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 6.dp.toPx()
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (animated > 0.001f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(color, TokPalette.Teal, TokPalette.Indigo, color)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${(animated * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.SansSerif
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "USED",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 0.8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BrandWordmark(
    style: androidx.compose.ui.text.TextStyle,
    letterSpacing: androidx.compose.ui.unit.TextUnit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "TOK",
            style = style.copy(
                brush = brandBrush(),
                fontWeight = FontWeight.Bold,
                letterSpacing = letterSpacing
            ),
            maxLines = 1,
            softWrap = false
        )
        Text(
            " // ",
            style = style.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.sp,
                color = TokPalette.Cyan.copy(alpha = 0.9f)
            ),
            maxLines = 1,
            softWrap = false
        )
        Text(
            "9771",
            style = style.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = letterSpacing,
                color = MaterialTheme.colorScheme.onSurface
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun BrandBar(
    armed: Boolean,
    modifier: Modifier = Modifier,
    version: String = "2.0"
) {
    Column(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(58.dp)
                        .background(haloBrush(TokPalette.Cyan), CircleShape)
                )
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(brandBrush())
                        .padding(1.dp)
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF122B3D), Color(0xFF071722))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_logo_mark),
                            contentDescription = "TOK 9771 logo",
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    "FUEL RELIEF AUTOPILOT",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TokPalette.InkSoft,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                BrandWordmark(
                    style = MaterialTheme.typography.titleLarge,
                    letterSpacing = 0.2.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(
                    label = if (armed) "Armed" else "Standby",
                    color = if (armed) TokPalette.Green else TokPalette.Amber
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "SYS v$version",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace
                    ),
                    letterSpacing = 0.2.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0x8CFFFFFF),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
fun InfoChip(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = Color(0xB8FFFFFF),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, Color(0xCCFFFFFF))
    ) {
        Row(
            Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun StatusRow(
    label: String,
    detail: String,
    ok: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatusDot(ok)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = if (ok) "Allowed" else "Off",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (ok) TokPalette.Green else MaterialTheme.colorScheme.error
        )
    }
}

@Composable
fun NavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.padding(8.dp).size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .shadow(
                elevation = 16.dp,
                shape = buttonShape,
                ambientColor = Color(0x401B6F94),
                spotColor = Color(0x55207FA6)
            )
            .clip(buttonShape)
            .background(energyBrush())
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x33FFFFFF), Color(0x0DFFFFFF), Color.Transparent)
                    )
                )
        )
        Text(
            text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.3.sp,
            color = Color.White
        )
    }
}

/** Secondary action: a frosted white pill that sits quietly on the glass cards. */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(15.dp),
        color = Color(0x4DFFFFFF),
        border = BorderStroke(1.dp, Color(0x66FFFFFF))
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = TokPalette.InkSoft
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = TokPalette.Ink,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Consistent frosted glass panel used by every screen. */
@Composable
fun HudCard(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = cardShape,
                ambientColor = Color(0x2413384F),
                spotColor = Color(0x2E13384F)
            ),
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, TokPalette.GlassEdge)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(glassBrush())
        ) {
            // Faint accent wash gives each card a sense of depth without noise.
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to accent.copy(alpha = 0.10f),
                            0.55f to Color.Transparent
                        )
                    )
            )
            // Top-edge sheen, like light catching a pane of glass.
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0x59FFFFFF),
                            0.16f to Color(0x10FFFFFF),
                            1f to Color.Transparent
                        )
                    )
            )
            Box {
                content()
            }
        }
    }
}

@Composable
fun NeonIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        modifier = modifier.size(40.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xB8FFFFFF),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.26f))
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(18.dp),
                tint = tint
            )
        }
    }
}

/** Bottom navigation tab descriptor. */
data class NavTab(val label: String, val icon: ImageVector)

/** Floating glass navigation bar with a soft active pill. */
@Composable
fun NeonBottomBar(
    tabs: List<NavTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    badgeTabs: Set<Int> = emptySet()
) {
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color(0x3DFFFFFF)),
            shadowElevation = 22.dp
        ) {
            Box(Modifier.background(navGlassBrush())) {
                // Glass sheen across the top edge of the bar.
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x2EFFFFFF),
                                0.45f to Color.Transparent,
                                1f to Color(0x14000000)
                            )
                        )
                )
                Row(
                    Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val active = index == selected
                        val background by animateColorAsState(
                            targetValue = if (active) {
                                Color(0x6645C6CC)
                            } else {
                                Color.Transparent
                            },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "nav-background"
                        )
                        val foreground by animateColorAsState(
                            targetValue = if (active) {
                                Color(0xFFFFFFFF)
                            } else {
                                Color(0xFFE8F2F7)
                            },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "nav-foreground"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(background)
                                .clickable { onSelect(index) }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    tab.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = foreground
                                )
                                if (index in badgeTabs) {
                                    Box(
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .size(6.dp)
                                            .background(TokPalette.Ice, CircleShape)
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                tab.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.8.sp,
                                color = foreground,
                                maxLines = 1
                            )
                        }
                    }
                }
                // Thin cyan highlight under the active tab.
                Row(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    tabs.forEachIndexed { index, _ ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height(2.dp)
                                .background(
                                    if (index == selected) {
                                        Brush.horizontalGradient(
                                            listOf(Color.Transparent, Color(0xFF7FEFF2), Color.Transparent)
                                        )
                                    } else {
                                        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}

/** "12:34" or "2d 04:17:32" — used by the live countdown. */
fun formatDuration(duration: Duration): String {
    if (duration.isNegative || duration.isZero) return "00:00"
    val totalSeconds = duration.seconds
    val days = totalSeconds / 86_400
    val hours = (totalSeconds % 86_400) / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    return if (days > 0) {
        "%dd %02d:%02d:%02d".format(days, hours, minutes, seconds)
    } else {
        "%02d:%02d:%02d".format(hours, minutes, seconds)
    }
}

fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

fun openTimePicker(context: Context, initialMinute: Int, onPicked: (Int) -> Unit) {
    TimePickerDialog(
        context,
        { _, hour, minute -> onPicked(hour * 60 + minute) },
        initialMinute / 60,
        initialMinute % 60,
        true
    ).show()
}

fun openDatePicker(context: Context, initial: LocalDate, onPicked: (LocalDate) -> Unit) {
    DatePickerDialog(
        context,
        { _, year, month, day -> onPicked(LocalDate.of(year, month + 1, day)) },
        initial.year,
        initial.monthValue - 1,
        initial.dayOfMonth
    ).show()
}
