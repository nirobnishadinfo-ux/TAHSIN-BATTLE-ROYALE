package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GameSettings
import com.example.data.PlayerStats
import com.example.ui.components.EmberParticlesOverlay
import com.example.ui.components.TacticalMenuButton
import com.example.ui.components.TahsinBackdropImage
import com.example.ui.components.TahsinLogo
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.RussoOneFontFamily
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalGoldBright
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSlateDark
import com.example.ui.theme.TacticalSteelBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZoneCyan

@Composable
fun MainMenuScreen(
    stats: PlayerStats,
    settings: GameSettings,
    onStartGame: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHowToPlay: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val avatarPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_player_avatar_1798653208674) else null

    Box(modifier = Modifier.fillMaxSize().background(TacticalObsidian)) {
        // Dramatic lobby backdrop with soldier on right, negative space on left
        TahsinBackdropImage(
            resId = R.drawable.img_menu_hero_1798653207028,
            contentDescription = stringResource(R.string.cd_menu_bg)
        )

        // Left-weighted dark gradient so buttons pop sharply while hero soldier shines
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xE8080C12),
                        0.45f to Color(0xA6080C12),
                        0.78f to Color(0x28080C12),
                        1.0f to Color(0x55080C12)
                    )
                )
        )

        EmberParticlesOverlay(count = 16)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            // Top Bar: Player Profile Chip (TAHSIN) on left, quick career summary on right
            Row(
                modifier = Modifier.align(Alignment.TopStart),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(TacticalSlateDark.copy(alpha = 0.85f))
                        .border(1.2.dp, TacticalGold.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenProfile)
                        .testTag("header_profile_badge")
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_player_avatar_1798653208674,
                        contentDescription = stringResource(R.string.cd_player_avatar),
                        placeholder = avatarPreview,
                        error = avatarPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, TacticalGold, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stats.playerName, // TAHSIN
                                fontFamily = RussoOneFontFamily,
                                fontSize = 16.sp,
                                letterSpacing = 1.4.sp,
                                color = TacticalGoldBright
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(TacticalGold.copy(alpha = 0.22f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "LV.${stats.level}",
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = TacticalGoldBright
                                )
                            }
                        }
                        Text(
                            text = stats.rankTitle,
                            fontFamily = ChakraPetchFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Top-right mini stats + graphics tag
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MenuMiniStat(
                    icon = Icons.Default.EmojiEvents,
                    value = "${stats.wins}",
                    label = "WINS",
                    accent = TacticalGoldBright
                )
                MenuMiniStat(
                    value = "${stats.kills}",
                    label = "KILLS",
                    accent = TextPrimary
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(TacticalSlateDark.copy(alpha = 0.82f))
                        .border(1.dp, ZoneCyan.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${settings.graphicsQuality.label} • ${settings.botCount + 1}P",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = ZoneCyan
                    )
                }
            }

            // Left command column: Logo + 4 Primary Menu Buttons
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(top = 42.dp)
                    .width(292.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                TahsinLogo(
                    titleSize = 48.sp,
                    subtitleSize = 13.sp,
                    centered = false
                )
                Spacer(modifier = Modifier.height(4.dp))

                TacticalMenuButton(
                    label = stringResource(R.string.menu_start_game),
                    subtitle = "SOLO VS ${settings.botCount} AI BOTS • 3D ISLAND",
                    icon = Icons.Default.PlayArrow,
                    primary = true,
                    testTag = "start_game_button",
                    onClick = onStartGame
                )
                TacticalMenuButton(
                    label = stringResource(R.string.menu_settings),
                    icon = Icons.Default.Settings,
                    testTag = "settings_button",
                    onClick = onOpenSettings
                )
                TacticalMenuButton(
                    label = stringResource(R.string.menu_how_to_play),
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    testTag = "how_to_play_button",
                    onClick = onOpenHowToPlay
                )
                TacticalMenuButton(
                    label = stringResource(R.string.menu_player_profile),
                    icon = Icons.Default.Person,
                    testTag = "profile_button",
                    onClick = onOpenProfile
                )
            }

            // Bottom-right operator tag over hero scene
            Column(
                modifier = Modifier.align(Alignment.BottomEnd),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "OPERATOR: TAHSIN",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 2.sp,
                    color = TacticalGoldBright
                )
                Text(
                    text = "READY FOR DEPLOYMENT",
                    fontFamily = ChakraPetchFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 1.6.sp,
                    color = TextPrimary.copy(alpha = 0.72f)
                )
            }
        }
    }
}

@Composable
private fun MenuMiniStat(
    value: String,
    label: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(TacticalSlateDark.copy(alpha = 0.82f))
            .border(1.dp, TacticalSteelBorder.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(text = value, fontFamily = RussoOneFontFamily, fontSize = 14.sp, color = accent)
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = TextSecondary
        )
    }
}
