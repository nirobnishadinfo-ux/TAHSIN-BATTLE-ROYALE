package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SentimentVeryDissatisfied
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HudSnapshot
import com.example.ui.components.TacticalMenuButton
import com.example.ui.components.TacticalStatTile
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.RussoOneFontFamily
import com.example.ui.theme.StormRed
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalGoldBright
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSlateDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZoneCyan

@Composable
fun PauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalObsidian.copy(alpha = 0.72f))
    ) {
        Column(
            modifier = Modifier
                .width(340.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(TacticalSlateDark.copy(alpha = 0.96f))
                .border(1.5.dp, TacticalGold.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "TAHSIN BATTLE ROYALE",
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.6.sp,
                color = TacticalGoldBright
            )
            Text(
                text = stringResource(R.string.pause_title),
                fontFamily = RussoOneFontFamily,
                fontSize = 26.sp,
                letterSpacing = 1.8.sp,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            TacticalMenuButton(
                label = stringResource(R.string.pause_resume),
                icon = Icons.Default.PlayArrow,
                primary = true,
                testTag = "resume_button",
                height = 52.dp,
                onClick = onResume
            )
            TacticalMenuButton(
                label = stringResource(R.string.pause_restart),
                icon = Icons.Default.Refresh,
                testTag = "restart_button",
                onClick = onRestart
            )
            TacticalMenuButton(
                label = stringResource(R.string.pause_quit),
                icon = Icons.Default.Home,
                testTag = "quit_to_menu_button",
                onClick = onMainMenu
            )
        }
    }
}

@Composable
fun MatchResultOverlay(
    victory: Boolean,
    hud: HudSnapshot,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit
) {
    val accent = if (victory) TacticalGoldBright else StormRed
    val title = if (victory) stringResource(R.string.result_victory) else stringResource(R.string.result_defeat)
    val mins = hud.survivalSeconds / 60
    val secs = hud.survivalSeconds % 60

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(
                        accent.copy(alpha = 0.22f),
                        TacticalObsidian.copy(alpha = 0.88f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .width(460.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(TacticalSlateDark.copy(alpha = 0.94f))
                .border(2.dp, accent.copy(alpha = 0.9f), RoundedCornerShape(16.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (victory) Icons.Default.EmojiEvents else Icons.Default.SentimentVeryDissatisfied,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(34.dp)
                )
                Column {
                    Text(
                        text = if (victory) "TAHSIN • #1 CHAMPION" else "TAHSIN • RANK #${hud.placement} / ${hud.totalParticipants}",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.4.sp,
                        color = accent
                    )
                    Text(
                        text = title,
                        fontFamily = RussoOneFontFamily,
                        fontSize = 30.sp,
                        letterSpacing = 2.sp,
                        color = TextPrimary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TacticalStatTile(
                    label = "KILLS",
                    value = "${hud.kills}",
                    accent = StormRed,
                    modifier = Modifier.weight(1f)
                )
                TacticalStatTile(
                    label = "DAMAGE",
                    value = "${hud.damageDealt}",
                    accent = TacticalGoldBright,
                    modifier = Modifier.weight(1f)
                )
                TacticalStatTile(
                    label = "SURVIVED",
                    value = String.format("%d:%02d", mins, secs),
                    accent = ZoneCyan,
                    modifier = Modifier.weight(1f)
                )
                TacticalStatTile(
                    label = "DISTANCE",
                    value = "${hud.distanceMeters}m",
                    accent = Color.White,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TacticalMenuButton(
                    label = stringResource(R.string.result_play_again),
                    icon = Icons.Default.Refresh,
                    primary = true,
                    testTag = "play_again_button",
                    height = 52.dp,
                    modifier = Modifier.weight(1f),
                    onClick = onPlayAgain
                )
                TacticalMenuButton(
                    label = stringResource(R.string.result_menu),
                    icon = Icons.Default.Home,
                    testTag = "result_menu_button",
                    height = 52.dp,
                    modifier = Modifier.weight(0.85f),
                    onClick = onMainMenu
                )
            }

            Text(
                text = "BETTER LUCK, SOLDIER • TAHSIN BATTLE ROYALE",
                fontFamily = ChakraPetchFontFamily,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                color = TextSecondary.copy(alpha = 0.7f)
            )
        }
    }
}
