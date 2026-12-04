package com.example.tok9771.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tok9771.UpdateInfo
import com.example.tok9771.UpdateInstaller

/**
 * Slim always-visible strip that appears under the brand bar on every tab when a
 * newer build is known. Tapping it opens the Update Center on Home.
 */
@Composable
fun UpdateBanner(
    info: UpdateInfo,
    onOpen: () -> Unit,
    onInstall: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(16.dp),
        color = TokPalette.Green.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, TokPalette.Green.copy(alpha = 0.42f))
    ) {
        Row(
            Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            TokPalette.Green.copy(alpha = 0.10f),
                            TokPalette.Cyan.copy(alpha = 0.04f)
                        )
                    )
                )
                .padding(start = 13.dp, end = 4.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PulseDot(color = TokPalette.Green, size = 8.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "UPDATE AVAILABLE · v${info.versionName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    color = TokPalette.Green
                )
                Text(
                    info.notes.ifBlank { "Tap to download and install the new build." },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            val downloading = UpdateInstaller.downloading
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = TokPalette.Green.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, TokPalette.Green.copy(alpha = 0.55f))
            ) {
                Text(
                    if (downloading) {
                        val percent = (UpdateInstaller.progress * 100).toInt()
                        if (UpdateInstaller.progressKnown) "$percent%" else "…"
                    } else {
                        "INSTALL"
                    },
                    modifier = Modifier
                        .clickable {
                            if (downloading) onOpen() else onInstall()
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    color = TokPalette.Green
                )
            }
            Icon(
                Icons.Filled.Close,
                contentDescription = "Dismiss update banner",
                modifier = Modifier
                    .clickable(onClick = onDismiss)
                    .padding(9.dp)
                    .size(15.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
