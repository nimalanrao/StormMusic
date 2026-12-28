package com.music.storm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.storm.data.settings.AppSettings
import com.music.storm.ui.components.AlertAction
import com.music.storm.ui.components.AlertRule
import com.music.storm.ui.components.AlertScaffold
import dev.chrisbanes.haze.HazeState

/**
 * Centered middle-menu warning before Karaoke (Beta) is turned on.
 * Styled after Storm's frosted middle dialog cards (see docs/MIDDLE_MENU_GUIDE.md).
 */
object KaraokeAlert {
    var asking by mutableStateOf(false)
}

@Composable
fun KaraokeAlertHost(hazeState: HazeState) {
    if (!KaraokeAlert.asking) return
    AlertScaffold(
        hazeState = hazeState,
        onDismiss = { KaraokeAlert.asking = false },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF9F0A).copy(alpha = 0.16f))
                    .border(0.75.dp, Color(0xFFFF9F0A).copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = Color(0xFFFF9F0A),
                    modifier = Modifier.size(24.dp),
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color(0xFFFF9F0A).copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "BETA · EXPERIMENTAL",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = Color(0xFFFF9F0A),
                )
            }

            Text(
                text = "Turn on Karaoke (Beta)?",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Text(
                text = "Are you sure? Karaoke mode is still in early beta, not ready yet, and most likely won't work at all on many songs or devices. It also stops Automix and increases battery and heat usage.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    lineHeight = 18.5.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
        }

        AlertRule()
        AlertAction(
            label = "Yes, Enable Beta",
            emphasised = true,
            onClick = {
                KaraokeAlert.asking = false
                AppSettings.setKaraokeFeature(true)
            },
        )
        AlertRule()
        AlertAction(
            label = "Cancel",
            emphasised = false,
            onClick = { KaraokeAlert.asking = false },
        )
    }
}
