package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.GraphicsQuality
import com.example.data.PlayerStats
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalStatTile
import com.example.ui.components.TahsinBackdropImage
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.RussoOneFontFamily
import com.example.ui.theme.StormRed
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalGoldBright
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSlateDark
import com.example.ui.theme.TacticalSlateMid
import com.example.ui.theme.TacticalSteelBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZoneCyan
import java.util.Locale

@Composable
private fun SubScreenScaffold(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(TacticalObsidian)) {
        TahsinBackdropImage(
            resId = R.drawable.img_splash_island_1798653205992,
            contentDescription = stringResource(R.string.cd_splash_bg)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xDA080C12), Color(0xEC080C12))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 22.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(TacticalSlateMid.copy(alpha = 0.9f))
                        .border(1.dp, TacticalSteelBorder, RoundedCornerShape(8.dp))
                        .testTag("subscreen_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.menu_back),
                        tint = TacticalGoldBright
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = title,
                        fontFamily = RussoOneFontFamily,
                        fontSize = 24.sp,
                        letterSpacing = 2.sp,
                        color = TacticalGoldBright
                    )
                    Text(
                        text = subtitle,
                        fontFamily = ChakraPetchFontFamily,
                        fontSize = 11.sp,
                        letterSpacing = 1.4.sp,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "TAHSIN BATTLE ROYALE",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                    color = TextSecondary.copy(alpha = 0.7f)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onUpdateSettings: (GameSettings) -> Unit,
    onBack: () -> Unit
) {
    SubScreenScaffold(
        title = stringResource(R.string.settings_title),
        subtitle = "OPTIMIZE PERFORMANCE FOR YOUR ANDROID PHONE",
        onBack = onBack
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left Column: Performance & Difficulty
            TacticalCard(modifier = Modifier.weight(1f).fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_graphics),
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = TacticalGoldBright
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GraphicsQuality.entries.forEach { q ->
                            val selected = settings.graphicsQuality == q
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) TacticalGold else TacticalSlateMid)
                                    .border(1.dp, if (selected) Color.White else TacticalSteelBorder, RoundedCornerShape(8.dp))
                                    .clickable { onUpdateSettings(settings.copy(graphicsQuality = q)) }
                                    .testTag("graphics_${q.name.lowercase()}")
                            ) {
                                Text(
                                    text = q.label,
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (selected) TacticalObsidian else TextPrimary
                                )
                            }
                        }
                    }

                    Text(
                        text = "${stringResource(R.string.settings_sensitivity)}  •  ${String.format(Locale.US, "%.1fx", settings.sensitivity)}",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = TacticalGoldBright
                    )
                    Slider(
                        value = settings.sensitivity,
                        onValueChange = { onUpdateSettings(settings.copy(sensitivity = it)) },
                        valueRange = 0.4f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = TacticalGoldBright,
                            activeTrackColor = TacticalGold,
                            inactiveTrackColor = TacticalSteelBorder
                        ),
                        modifier = Modifier.testTag("sensitivity_slider")
                    )

                    Text(
                        text = "${stringResource(R.string.settings_bots)}  •  ${settings.botCount} ENEMIES",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = TacticalGoldBright
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7, 11, 15).forEach { count ->
                            val selected = settings.botCount == count
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) ZoneCyan else TacticalSlateMid)
                                    .border(1.dp, if (selected) Color.White else TacticalSteelBorder, RoundedCornerShape(8.dp))
                                    .clickable { onUpdateSettings(settings.copy(botCount = count)) }
                                    .testTag("bots_$count")
                            ) {
                                Text(
                                    text = "$count BOTS",
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (selected) TacticalObsidian else TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Right Column: Toggles
            TacticalCard(modifier = Modifier.weight(1f).fillMaxSize(), accent = ZoneCyan) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_audio),
                        checked = settings.soundEnabled,
                        testTag = "toggle_sound",
                        onToggle = { onUpdateSettings(settings.copy(soundEnabled = it)) }
                    )
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_vibration),
                        checked = settings.vibrationEnabled,
                        testTag = "toggle_vibration",
                        onToggle = { onUpdateSettings(settings.copy(vibrationEnabled = it)) }
                    )
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_invert_y),
                        checked = settings.invertY,
                        testTag = "toggle_invert_y",
                        onToggle = { onUpdateSettings(settings.copy(invertY = it)) }
                    )
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_auto_pickup),
                        checked = settings.autoPickup,
                        testTag = "toggle_auto_pickup",
                        onToggle = { onUpdateSettings(settings.copy(autoPickup = it)) }
                    )
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_fps),
                        checked = settings.showFps,
                        testTag = "toggle_fps",
                        onToggle = { onUpdateSettings(settings.copy(showFps = it)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onToggle: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(TacticalSlateMid.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp)
    ) {
        Text(
            text = label,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TacticalObsidian,
                checkedTrackColor = TacticalGold,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = TacticalSlateDark
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun HowToPlayScreen(onBack: () -> Unit) {
    SubScreenScaffold(
        title = stringResource(R.string.howto_title),
        subtitle = "MASTER THE 3D ISLAND & BE THE LAST ONE STANDING",
        onBack = onBack
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GuideCard(
                icon = Icons.Default.Gamepad,
                title = "MOVEMENT & AIM",
                accent = TacticalGold,
                points = listOf(
                    "Use the LEFT joystick to walk and push forward to sprint.",
                    "Drag anywhere on the open screen to rotate your 3D camera.",
                    "Tap JUMP to leap over terrain and dodge enemy shots."
                ),
                modifier = Modifier.weight(1f)
            )
            GuideCard(
                icon = Icons.Default.GpsFixed,
                title = "COMBAT & LOOT",
                accent = StormRed,
                points = listOf(
                    "Hold FIRE to shoot; tap AIM for tight over-the-shoulder ADS.",
                    "Collect M4-AR, VIPER SMG, SG-12 Shotgun & HAWK .338 Sniper.",
                    "Tap weapon slots to swap guns, RLD to reload, MED to heal."
                ),
                modifier = Modifier.weight(1f)
            )
            GuideCard(
                icon = Icons.Default.DirectionsCar,
                title = "VEHICLES",
                accent = HealthGreen,
                points = listOf(
                    "Walk up to any armored SUV on the roads and tap DRIVE.",
                    "Use GAS, BRAKE & steer pads to race across compounds.",
                    "High-speed impacts eliminate enemy bots instantly!"
                ),
                modifier = Modifier.weight(1f)
            )
            GuideCard(
                icon = Icons.Default.Radar,
                title = "SAFE ZONE",
                accent = ZoneCyan,
                points = listOf(
                    "Follow the minimap: stay inside the glowing cyan ring.",
                    "The white circle previews the next safe zone location.",
                    "Eliminate every AI bot and claim VICTORY ROYALE #1!"
                ),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GuideCard(
    icon: ImageVector,
    title: String,
    accent: Color,
    points: List<String>,
    modifier: Modifier = Modifier
) {
    TacticalCard(modifier = modifier.fillMaxSize(), accent = accent) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.2f))
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TextPrimary
                )
            }
            points.forEach { pt ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "•", color = accent, fontWeight = FontWeight.Bold)
                    Text(
                        text = pt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerProfileScreen(
    stats: PlayerStats,
    onResetStats: () -> Unit,
    onBack: () -> Unit
) {
    val avatarPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_player_avatar_1798653208674) else null

    SubScreenScaffold(
        title = stringResource(R.string.profile_title),
        subtitle = "CAREER RECORD • ${stats.playerName}",
        onBack = onBack
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left: Operator Identity Card
            TacticalCard(modifier = Modifier.width(248.dp).fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    AsyncImage(
                        model = R.drawable.img_player_avatar_1798653208674,
                        contentDescription = stringResource(R.string.cd_player_avatar),
                        placeholder = avatarPreview,
                        error = avatarPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, TacticalGold, CircleShape)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stats.playerName, // TAHSIN
                        fontFamily = RussoOneFontFamily,
                        fontSize = 26.sp,
                        letterSpacing = 2.sp,
                        color = TacticalGoldBright
                    )
                    Text(
                        text = "LEVEL ${stats.level}  •  ${stats.rankTitle}",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = ZoneCyan,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onResetStats,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TacticalSlateMid,
                            contentColor = StormRed
                        ),
                        modifier = Modifier.height(48.dp).testTag("reset_stats_button")
                    ) {
                        Icon(imageVector = Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.profile_reset),
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Right: Stats Grid
            TacticalCard(modifier = Modifier.weight(1f).fillMaxSize(), accent = ZoneCyan) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TacticalStatTile(
                            label = stringResource(R.string.profile_matches),
                            value = "${stats.matchesPlayed}",
                            accent = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TacticalStatTile(
                            label = stringResource(R.string.profile_wins),
                            value = "${stats.wins}",
                            accent = TacticalGoldBright,
                            modifier = Modifier.weight(1f)
                        )
                        TacticalStatTile(
                            label = stringResource(R.string.profile_win_rate),
                            value = "${stats.winRatePercent}%",
                            accent = HealthGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TacticalStatTile(
                            label = stringResource(R.string.profile_eliminations),
                            value = "${stats.kills}",
                            accent = StormRed,
                            modifier = Modifier.weight(1f)
                        )
                        TacticalStatTile(
                            label = stringResource(R.string.profile_kd),
                            value = String.format(Locale.US, "%.2f", stats.kdRatio),
                            accent = ZoneCyan,
                            modifier = Modifier.weight(1f)
                        )
                        TacticalStatTile(
                            label = stringResource(R.string.profile_best_kills),
                            value = "${stats.bestKills}",
                            accent = TacticalGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(TacticalSlateMid.copy(alpha = 0.65f))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CAREER DAMAGE DEALT",
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                            Text(
                                text = "${stats.totalDamage} DMG",
                                fontFamily = RussoOneFontFamily,
                                fontSize = 16.sp,
                                color = TacticalGoldBright
                            )
                        }
                    }
                }
            }
        }
    }
}
