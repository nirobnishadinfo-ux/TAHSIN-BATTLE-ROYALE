package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HudSnapshot
import com.example.engine.GameSimulation
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.StormRed
import com.example.ui.theme.TacticalAmberDeep
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalGoldBright
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSlateDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.ZoneCyan
import kotlin.math.sqrt

/**
 * Multi-touch mobile joystick + combat action cluster / vehicle driving controls.
 */
@Composable
fun TouchControlsOverlay(
    hud: HudSnapshot,
    sim: GameSimulation,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (hud.inVehicle) {
            VehicleControlsOverlay(sim = sim, hud = hud)
        } else {
            // Left thumbstick (movement + sprint)
            VirtualJoystick(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 24.dp, bottom = 22.dp),
                onMove = { ix, iy ->
                    sim.moveInputX = ix
                    sim.moveInputY = iy
                }
            )

            // Secondary left-above context pills: Medkit / Drive / Loot
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 166.dp, bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (hud.nearVehicle) {
                    CompactActionPill(
                        label = "DRIVE",
                        icon = Icons.Default.DirectionsCar,
                        tint = TacticalGold,
                        testTag = "drive_button",
                        onClick = { sim.requestInteractVehicle() }
                    )
                }
                if (hud.nearLootLabel != null) {
                    CompactActionPill(
                        label = "LOOT ${hud.nearLootLabel}",
                        icon = Icons.Default.Inventory2,
                        tint = ZoneCyan,
                        testTag = "loot_button",
                        onClick = { sim.requestPickupLoot() }
                    )
                }
                if (hud.medkits > 0 && hud.health < hud.maxHealth) {
                    CompactActionPill(
                        label = "MED (${hud.medkits})",
                        icon = Icons.Default.LocalHospital,
                        tint = HealthGreen,
                        testTag = "heal_button",
                        onClick = { sim.requestHeal() }
                    )
                }
            }

            // Right thumb combat cluster
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 22.dp, bottom = 20.dp)
                    .size(216.dp)
            ) {
                // Primary FIRE button (hold to shoot)
                HoldActionCircle(
                    label = "FIRE",
                    size = 86.dp,
                    accent = TacticalGold,
                    isActive = false,
                    testTag = "fire_button",
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 6.dp),
                    onPressChanged = { pressed -> sim.firingInput = pressed }
                )

                // Secondary AIM / ADS button (toggle or hold feel)
                TapActionCircle(
                    label = if (hud.isAds) "ADS ON" else "AIM",
                    icon = Icons.Default.GpsFixed,
                    size = 56.dp,
                    accent = if (hud.isAds) ZoneCyan else TextPrimary,
                    active = hud.isAds,
                    testTag = "ads_button",
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = 10.dp, top = 8.dp),
                    onClick = { sim.adsInput = !sim.adsInput }
                )

                // JUMP button
                TapActionCircle(
                    label = "JUMP",
                    icon = Icons.Default.ArrowUpward,
                    size = 54.dp,
                    accent = TextPrimary,
                    active = false,
                    testTag = "jump_button",
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 26.dp, top = 28.dp),
                    onClick = { sim.requestJump() }
                )

                // RELOAD button
                TapActionCircle(
                    label = "RLD",
                    icon = Icons.Default.Refresh,
                    size = 50.dp,
                    accent = if (hud.isReloading) TacticalGold else TextPrimary,
                    active = hud.isReloading,
                    testTag = "reload_button",
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 52.dp, bottom = 2.dp),
                    onClick = { sim.requestReload() }
                )
            }
        }
    }
}

@Composable
private fun VehicleControlsOverlay(sim: GameSimulation, hud: HudSnapshot) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Left: Steering L/R
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 26.dp, bottom = 26.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HoldIconPad(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                size = 68.dp,
                accent = TextPrimary,
                testTag = "steer_left_button",
                onPressChanged = { sim.steerLeftInput = it }
            )
            HoldIconPad(
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                size = 68.dp,
                accent = TextPrimary,
                testTag = "steer_right_button",
                onPressChanged = { sim.steerRightInput = it }
            )
        }

        // Speed badge bottom center
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(TacticalObsidian.copy(alpha = 0.78f))
                .border(1.dp, TacticalGold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(
                text = "${hud.vehicleSpeedKmh} KM/H",
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = TacticalGoldBright
            )
        }

        // Right: EXIT, BRAKE, GAS
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 26.dp, bottom = 26.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CompactActionPill(
                label = "EXIT",
                icon = Icons.Default.ExitToApp,
                tint = StormRed,
                testTag = "exit_vehicle_button",
                onClick = { sim.requestInteractVehicle() }
            )
            HoldIconPad(
                icon = Icons.Default.ArrowDownward,
                size = 62.dp,
                accent = StormRed,
                testTag = "brake_button",
                onPressChanged = { sim.brakeInput = it }
            )
            HoldIconPad(
                icon = Icons.Default.ArrowUpward,
                size = 80.dp,
                accent = HealthGreen,
                testTag = "gas_button",
                onPressChanged = { sim.gasInput = it }
            )
        }
    }
}

@Composable
private fun VirtualJoystick(
    modifier: Modifier = Modifier,
    size: Dp = 126.dp,
    onMove: (Float, Float) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(size)
            .testTag("movement_joystick")
            .pointerInput(Unit) {
                val maxR = this.size.width * 0.38f
                detectDragGestures(
                    onDragStart = { start ->
                        active = true
                        val cx = this.size.width * 0.5f
                        val cy = this.size.height * 0.5f
                        val dx = start.x - cx
                        val dy = start.y - cy
                        val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                        val clamped = dist.coerceAtMost(maxR)
                        knobOffset = Offset((dx / dist) * clamped, (dy / dist) * clamped)
                        onMove(knobOffset.x / maxR, -knobOffset.y / maxR)
                    },
                    onDragEnd = {
                        active = false
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        active = false
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val cx = this.size.width * 0.5f
                        val cy = this.size.height * 0.5f
                        val dx = change.position.x - cx
                        val dy = change.position.y - cy
                        val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                        val clamped = dist.coerceAtMost(maxR)
                        knobOffset = Offset((dx / dist) * clamped, (dy / dist) * clamped)
                        onMove(knobOffset.x / maxR, -knobOffset.y / maxR)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
            val outerR = this.size.width * 0.48f
            drawCircle(
                color = TacticalObsidian.copy(alpha = if (active) 0.52f else 0.36f),
                radius = outerR,
                center = center
            )
            drawCircle(
                color = (if (active) TacticalGold else Color.White).copy(alpha = if (active) 0.65f else 0.28f),
                radius = outerR,
                center = center,
                style = Stroke(width = 2.5f)
            )
            // Direction tick marks
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = outerR * 0.55f,
                center = center,
                style = Stroke(width = 1.2f)
            )
            // Inner thumbstick knob
            val knobPos = Offset(center.x + knobOffset.x, center.y + knobOffset.y)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        if (active) TacticalGoldBright else Color.White.copy(alpha = 0.85f),
                        if (active) TacticalAmberDeep else TacticalSlateDark.copy(alpha = 0.88f)
                    ),
                    center = knobPos,
                    radius = outerR * 0.4f
                ),
                radius = outerR * 0.38f,
                center = knobPos
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.5f),
                radius = outerR * 0.38f,
                center = knobPos,
                style = Stroke(width = 1.8f)
            )
        }
    }
}

@Composable
private fun HoldActionCircle(
    label: String,
    size: Dp,
    accent: Color,
    isActive: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onPressChanged: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val engaged = pressed || isActive
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                if (engaged) {
                    Brush.radialGradient(listOf(TacticalGoldBright, TacticalAmberDeep))
                } else {
                    Brush.radialGradient(listOf(accent.copy(alpha = 0.72f), TacticalObsidian.copy(alpha = 0.78f)))
                }
            )
            .border(
                width = if (engaged) 3.dp else 2.dp,
                color = if (engaged) Color.White else accent.copy(alpha = 0.92f),
                shape = CircleShape
            )
            .testTag(testTag)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onPressChanged(true)
                        tryAwaitRelease()
                        pressed = false
                        onPressChanged(false)
                    }
                )
            }
    ) {
        Text(
            text = label,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            letterSpacing = 1.2.sp,
            color = if (engaged) TacticalObsidian else TextPrimary
        )
    }
}

@Composable
private fun TapActionCircle(
    label: String,
    icon: ImageVector,
    size: Dp,
    accent: Color,
    active: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                if (active) accent.copy(alpha = 0.35f) else TacticalObsidian.copy(alpha = 0.56f)
            )
            .border(1.5.dp, accent.copy(alpha = if (active) 1f else 0.65f), CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HoldIconPad(
    icon: ImageVector,
    size: Dp,
    accent: Color,
    testTag: String,
    onPressChanged: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (pressed) accent.copy(alpha = 0.6f) else TacticalObsidian.copy(alpha = 0.62f)
            )
            .border(2.dp, accent.copy(alpha = if (pressed) 1f else 0.72f), RoundedCornerShape(14.dp))
            .testTag(testTag)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onPressChanged(true)
                        tryAwaitRelease()
                        pressed = false
                        onPressChanged(false)
                    }
                )
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = testTag,
            tint = if (pressed) TacticalObsidian else TextPrimary,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
private fun CompactActionPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(TacticalObsidian.copy(alpha = 0.78f))
            .border(1.5.dp, tint.copy(alpha = 0.88f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = TextPrimary
        )
    }
}
