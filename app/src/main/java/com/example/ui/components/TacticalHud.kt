package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HudSnapshot
import com.example.data.WeaponType
import com.example.engine.IslandWorld
import com.example.ui.theme.ArmorBlue
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.RussoOneFontFamily
import com.example.ui.theme.StormRed
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalGoldBright
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSlateDark
import com.example.ui.theme.TacticalSteelBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZoneCyan
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TacticalHudOverlay(
    hud: HudSnapshot,
    showFps: Boolean,
    onSelectSlot: (Int) -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Damage screen-edge vignette flash
        if (hud.damageFlashAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(StormRed.copy(alpha = hud.damageFlashAlpha * 0.24f))
            )
        }

        // Dynamic Crosshair & Sniper ADS scope ring
        if (!hud.inVehicle) {
            CrosshairOverlay(
                spreadPx = hud.crosshairSpread,
                isAds = hud.isAds,
                isSniper = hud.slots.getOrNull(hud.activeSlot)?.weapon == WeaponType.SNIPER,
                hitAlpha = hud.hitMarkerAlpha,
                isKill = hud.hitMarkerKill,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Top-left: Tactical Radar Minimap
        TacticalMinimap(
            hud = hud,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 14.dp, top = 12.dp)
        )

        // Top-center: Compass + Safe zone status & storm warning
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CompassStrip(yawDeg = hud.playerYawDeg)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ZoneStatusPill(hud = hud)
                if (showFps) {
                    StatusChip(label = "FPS", value = hud.fps.toString(), accent = HealthGreen)
                }
            }
            if (hud.outsideZone) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(StormRed.copy(alpha = 0.88f))
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "OUTSIDE SAFE ZONE!",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                        color = TextPrimary
                    )
                }
            }
            if (hud.pickupToast != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(TacticalObsidian.copy(alpha = 0.82f))
                        .border(1.dp, TacticalGold.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = hud.pickupToast,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = TacticalGoldBright
                    )
                }
            }
        }

        // Top-right: Alive / Kills / Pause / Kill Feed
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 14.dp, top = 10.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusChip(label = "ALIVE", value = hud.aliveCount.toString(), accent = TacticalGoldBright)
                StatusChip(label = "KILLS", value = hud.kills.toString(), accent = StormRed)
                IconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(TacticalObsidian.copy(alpha = 0.72f))
                        .border(1.dp, TacticalSteelBorder, RoundedCornerShape(8.dp))
                        .testTag("pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = "Pause Match",
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            // Kill feed entries
            hud.killFeed.forEach { entry ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (entry.playerInvolved) TacticalObsidian.copy(alpha = 0.86f)
                            else TacticalObsidian.copy(alpha = 0.56f)
                        )
                        .border(
                            width = if (entry.playerInvolved) 1.dp else 0.dp,
                            color = if (entry.playerInvolved) TacticalGold else Color.Transparent,
                            shape = RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.killer,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (entry.killer == "TAHSIN") TacticalGoldBright else TextPrimary
                    )
                    Text(
                        text = " [${entry.weaponShort}] ",
                        fontFamily = ChakraPetchFontFamily,
                        fontSize = 9.sp,
                        color = ZoneCyan
                    )
                    Text(
                        text = entry.victim,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (entry.victim == "TAHSIN") StormRed else TextSecondary
                    )
                }
            }
        }

        // Bottom-center: Health, Armor, Healing/Reload progress & Weapon Slots
        if (!hud.inVehicle) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (hud.isHealing || hud.isReloading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(TacticalObsidian.copy(alpha = 0.82f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (hud.isHealing) "HEALING..." else "RELOADING...",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (hud.isHealing) HealthGreen else TacticalGold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        LinearProgressIndicator(
                            progress = { if (hud.isHealing) hud.healProgress else hud.reloadProgress },
                            color = if (hud.isHealing) HealthGreen else TacticalGold,
                            trackColor = TacticalSteelBorder,
                            modifier = Modifier.width(88.dp).height(5.dp).clip(RoundedCornerShape(3.dp))
                        )
                    }
                }

                // Armor + Health bars
                Column(
                    modifier = Modifier.width(236.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "Armor",
                            tint = ArmorBlue,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        LinearProgressIndicator(
                            progress = { (hud.armor / hud.maxArmor).coerceIn(0f, 1f) },
                            color = ArmorBlue,
                            trackColor = TacticalObsidian.copy(alpha = 0.7f),
                            modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${hud.armor.toInt()}",
                            fontFamily = ChakraPetchFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArmorBlue
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val hpColor = when {
                            hud.health < 30f -> StormRed
                            hud.health < 60f -> TacticalGold
                            else -> HealthGreen
                        }
                        LinearProgressIndicator(
                            progress = { (hud.health / hud.maxHealth).coerceIn(0f, 1f) },
                            color = hpColor,
                            trackColor = TacticalObsidian.copy(alpha = 0.75f),
                            modifier = Modifier.weight(1f).height(9.dp).clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${hud.health.toInt()}",
                            fontFamily = RussoOneFontFamily,
                            fontSize = 12.sp,
                            color = TextPrimary
                        )
                    }
                }

                // Weapon slots
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    hud.slots.forEachIndexed { idx, slot ->
                        val active = idx == hud.activeSlot
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (active) TacticalSlateDark.copy(alpha = 0.92f)
                                    else TacticalObsidian.copy(alpha = 0.62f)
                                )
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) TacticalGold else TacticalSteelBorder.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { onSelectSlot(idx) }
                                .testTag("weapon_slot_$idx")
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Column {
                                Text(
                                    text = slot.weapon.shortName,
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (active) TacticalGoldBright else TextSecondary
                                )
                                Text(
                                    text = "${slot.inMag} / ${slot.reserve}",
                                    fontFamily = RussoOneFontFamily,
                                    fontSize = 11.sp,
                                    color = if (slot.inMag == 0) StormRed else TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, value: String, accent: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(TacticalObsidian.copy(alpha = 0.76f))
            .border(1.dp, TacticalSteelBorder.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value,
            fontFamily = RussoOneFontFamily,
            fontSize = 14.sp,
            color = accent
        )
    }
}

@Composable
private fun ZoneStatusPill(hud: HudSnapshot) {
    val label = if (hud.zoneShrinking) "CLOSING" else "ZONE ${hud.zoneTimerSec}s"
    val color = if (hud.zoneShrinking) StormRed else ZoneCyan
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(TacticalObsidian.copy(alpha = 0.74f))
            .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$label  •  PH ${hud.zoneStage}",
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = color
        )
    }
}

@Composable
private fun CompassStrip(yawDeg: Float) {
    val norm = ((yawDeg % 360f) + 360f) % 360f
    val cardinal = when {
        norm < 22.5f || norm >= 337.5f -> "N"
        norm < 67.5f -> "NE"
        norm < 112.5f -> "E"
        norm < 157.5f -> "SE"
        norm < 202.5f -> "S"
        norm < 247.5f -> "SW"
        norm < 292.5f -> "W"
        else -> "NW"
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(TacticalObsidian.copy(alpha = 0.62f))
            .border(1.dp, TacticalSteelBorder.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 3.dp)
    ) {
        Text(
            text = "${norm.toInt()}°",
            fontFamily = ChakraPetchFontFamily,
            fontSize = 10.sp,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = cardinal,
            fontFamily = RussoOneFontFamily,
            fontSize = 12.sp,
            color = TacticalGoldBright
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "TAHSIN",
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 1.sp,
            color = TextSecondary.copy(alpha = 0.8f)
        )
    }
}

@Composable
private fun CrosshairOverlay(
    spreadPx: Float,
    isAds: Boolean,
    isSniper: Boolean,
    hitAlpha: Float,
    isKill: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(if (isAds && isSniper) 180.dp else 72.dp)) {
        val c = Offset(size.width * 0.5f, size.height * 0.5f)
        if (isAds && isSniper) {
            drawCircle(
                color = TacticalGold.copy(alpha = 0.85f),
                radius = size.minDimension * 0.44f,
                center = c,
                style = Stroke(width = 2.5f)
            )
            drawLine(Color.White.copy(alpha = 0.8f), Offset(0f, c.y), Offset(size.width, c.y), 1.4f)
            drawLine(Color.White.copy(alpha = 0.8f), Offset(c.x, 0f), Offset(c.x, size.height), 1.4f)
            drawCircle(StormRed, radius = 3.5f, center = c)
        } else {
            val gap = spreadPx.coerceIn(5f, 24f)
            val tick = 9f
            val col = if (isAds) ZoneCyan else Color.White.copy(alpha = 0.9f)
            drawLine(col, Offset(c.x - gap - tick, c.y), Offset(c.x - gap, c.y), 2.2f)
            drawLine(col, Offset(c.x + gap, c.y), Offset(c.x + gap + tick, c.y), 2.2f)
            drawLine(col, Offset(c.x, c.y - gap - tick), Offset(c.x, c.y - gap), 2.2f)
            drawLine(col, Offset(c.x, c.y + gap), Offset(c.x, c.y + gap + tick), 2.2f)
            drawCircle(TacticalGold, radius = 2.5f, center = c)
        }

        // Hit marker X flash
        if (hitAlpha > 0.05f) {
            val hmCol = (if (isKill) TacticalGoldBright else StormRed).copy(alpha = hitAlpha)
            val d1 = 7f; val d2 = 17f
            drawLine(hmCol, Offset(c.x - d2, c.y - d2), Offset(c.x - d1, c.y - d1), 3.2f)
            drawLine(hmCol, Offset(c.x + d2, c.y - d2), Offset(c.x + d1, c.y - d1), 3.2f)
            drawLine(hmCol, Offset(c.x - d2, c.y + d2), Offset(c.x - d1, c.y + d1), 3.2f)
            drawLine(hmCol, Offset(c.x + d2, c.y + d2), Offset(c.x + d1, c.y + d1), 3.2f)
        }
    }
}

@Composable
private fun TacticalMinimap(
    hud: HudSnapshot,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(106.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xCC0A1C26))
            .border(1.5.dp, TacticalGold.copy(alpha = 0.78f), RoundedCornerShape(10.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scale = size.width / (IslandWorld.PLAYABLE_RADIUS * 2.18f)
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            fun sx(wx: Float) = cx + wx * scale
            fun sy(wz: Float) = cy + wz * scale

            // Island landmass
            drawCircle(
                color = Color(0xFF2E5B34),
                radius = IslandWorld.PLAYABLE_RADIUS * scale,
                center = Offset(cx, cy)
            )
            // Sandy rim
            drawCircle(
                color = Color(0xFFBBA166),
                radius = IslandWorld.PLAYABLE_RADIUS * scale,
                center = Offset(cx, cy),
                style = Stroke(width = 3.5f)
            )
            // Asphalt road cross + ring
            drawLine(Color(0xFF474E56), Offset(sx(-108f), sy(0f)), Offset(sx(108f), sy(0f)), 2.5f)
            drawLine(Color(0xFF474E56), Offset(sx(0f), sy(-108f)), Offset(sx(0f), sy(108f)), 2.5f)
            drawCircle(
                color = Color(0xFF474E56),
                radius = IslandWorld.RING_ROAD_RADIUS * scale,
                center = Offset(cx, cy),
                style = Stroke(width = 2.2f)
            )
            // Buildings
            for (b in IslandWorld.buildings) {
                drawRect(
                    color = Color(0xFFCBD2D9),
                    topLeft = Offset(sx(b.minX), sy(b.minZ)),
                    size = Size((b.width * scale).coerceAtLeast(2f), (b.depth * scale).coerceAtLeast(2f))
                )
            }
            // Safe zone circle & next zone
            drawCircle(
                color = ZoneCyan,
                radius = hud.zoneRadius * scale,
                center = Offset(sx(hud.zoneX), sy(hud.zoneZ)),
                style = Stroke(width = 2f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.72f),
                radius = hud.nextZoneRadius * scale,
                center = Offset(sx(hud.nextZoneX), sy(hud.nextZoneZ)),
                style = Stroke(width = 1.2f)
            )
            // Dynamic dots: loot, vehicles, firing enemies
            for (dot in hud.minimapDots) {
                val col = when (dot.type) {
                    1 -> TacticalGold
                    2 -> StormRed
                    else -> HealthGreen.copy(alpha = 0.7f)
                }
                val rad = if (dot.type == 2) 3.2f else if (dot.type == 1) 2.6f else 1.5f
                drawCircle(col, radius = rad, center = Offset(sx(dot.x), sy(dot.z)))
            }
            // Player directional chevron
            val px = sx(hud.playerX)
            val py = sy(hud.playerZ)
            val yawRad = (hud.playerYawDeg * Math.PI / 180.0).toFloat()
            val fx = sin(yawRad)
            val fy = -cos(yawRad)
            val rx = cos(yawRad)
            val ry = sin(yawRad)
            val arrow = Path().apply {
                moveTo(px + fx * 6.5f, py + fy * 6.5f)
                lineTo(px - fx * 4f - rx * 4.5f, py - fy * 4f - ry * 4.5f)
                lineTo(px - fx * 4f + rx * 4.5f, py - fy * 4f + ry * 4.5f)
                close()
            }
            drawPath(arrow, color = TacticalGoldBright)
        }
    }
}
