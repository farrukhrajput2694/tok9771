package com.example.tok9771.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tok9771.R
import com.example.tok9771.SendTiming

@Composable
fun OnboardingScreen(
    onRequestPermissions: () -> Unit,
    onFinish: () -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    val pages = remember {
        listOf(
            OnboardPage(
                icon = Icons.Filled.Notifications,
                title = "Never miss a token",
                body = "When the 9771 SMS arrives, TOK//9771 reads the token date, expiry " +
                    "time, token number and vehicle number automatically.",
                accent = false
            ),
            OnboardPage(
                icon = Icons.Filled.Send,
                title = "Sends at the right moment",
                body = "You get reminded 1 hour and 15 minutes before expiry, and \"TOK\" is " +
                    "sent ${SendTiming.EXPIRY_DELAY_MINUTES} minutes after expiry so the new " +
                    "token does not replace the still-valid one.",
                accent = true
            ),
            OnboardPage(
                icon = Icons.Filled.CheckCircle,
                title = "Allow a few permissions",
                body = "SMS access reads the 9771 message and sends TOK. Notifications show " +
                    "reminders. Exact alarms keep the send on time.",
                accent = false
            )
        )
    }
    val lastPage = page == pages.lastIndex

    Column(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF6E93B0),
                        Color(0xFF9DBBD2),
                        Color(0xFFDCEBF6),
                        Color(0xFFA9C3D7),
                        Color(0xFF6B8AA3)
                    )
                )
            )
            .padding(24.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(54.dp)
                        .background(haloBrush(TokPalette.Cyan), CircleShape)
                )
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(brandBrush())
                        .padding(1.dp)
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF122B3D), Color(0xFF071722))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_logo_mark),
                            contentDescription = null,
                            modifier = Modifier.size(33.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "TOK//9771",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp
                )
                Text(
                    "Automatic fuel token assistant",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onFinish) { Text("Skip") }
        }

        Spacer(Modifier.height(18.dp))
        NeonProgressBar(progress = (page + 1f) / pages.size, height = 4.dp)
        Spacer(Modifier.height(14.dp))

        Spacer(Modifier.weight(1f))

        val current = pages[page]
        val accent = if (current.accent) TokPalette.Teal else TokPalette.Indigo
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = accent.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.26f)),
            modifier = Modifier.size(94.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    current.icon,
                    contentDescription = null,
                    modifier = Modifier.size(42.dp),
                    tint = accent
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        Text(
            current.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))
        Text(
            current.body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (lastPage) {
            Spacer(Modifier.height(20.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, TokPalette.GlassEdge)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PermissionLine("Receive & read SMS")
                    PermissionLine("Send SMS")
                    PermissionLine("Notifications")
                    PermissionLine("Exact alarms / background activity")
                }
            }
            Spacer(Modifier.height(16.dp))
            GradientButton(
                text = "Allow permissions",
                onClick = onRequestPermissions
            )
        }

        Spacer(Modifier.weight(1f))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            pages.indices.forEach { index ->
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (index == page) 22.dp else 7.dp, 7.dp)
                        .background(
                            if (index == page) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            CircleShape
                        )
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (page > 0) {
                TextButton(onClick = { page-- }) { Text("Back") }
            }
            Spacer(Modifier.weight(1f))
            GradientButton(
                text = if (lastPage) "Start TOK//9771" else "Next",
                onClick = {
                    if (lastPage) onFinish() else page++
                },
                modifier = Modifier.width(if (lastPage) 240.dp else 140.dp)
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "You can change every setting later.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PermissionLine(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.Star,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = TokPalette.Teal
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

private data class OnboardPage(
    val icon: ImageVector,
    val title: String,
    val body: String,
    val accent: Boolean
)
