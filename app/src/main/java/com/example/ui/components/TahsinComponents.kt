package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.RussoOneFontFamily
import com.example.ui.theme.TacticalAmberDeep
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalGoldBright
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSlateDark
import com.example.ui.theme.TacticalSlateMid
import com.example.ui.theme.TacticalSteelBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.random.Random

@Composable
fun TahsinBackdropImage(
    @DrawableRes resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
    offsetX: Float = 0f
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offsetX
            }
    )
}

/**
 * Bold metallic esports TAHSIN logo with animated sheen sweep and BATTLE ROYALE badge.
 * Rendered in crisp bundled Russo One font so spelling is always guaranteed to be "TAHSIN".
 */
@Composable
fun TahsinLogo(
    modifier: Modifier = Modifier,
    titleSize: TextUnit = 62.sp,
    subtitleSize: TextUnit = 18.sp,
    centered: Boolean = true
) {
    val infinite = rememberInfiniteTransition(label = "logo_sheen")
    val sheenProgress by infinite.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_pos"
    )

    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start

    Column(
        modifier = modifier,
        horizontalAlignment = alignment
    ) {
        Box {
            // Subtle extruded shadow backing for 3D emblem depth
            Text(
                text = "TAHSIN",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = RussoOneFontFamily,
                    fontSize = titleSize,
                    lineHeight = titleSize * 1.02f,
                    letterSpacing = 6.sp,
                    color = Color(0xCC000000)
                ),
                modifier = Modifier.graphicsLayer {
                    translationX = 4f
                    translationY = 6f
                }
            )
            // Metallic animated gold gradient text
            Text(
                text = "TAHSIN",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = RussoOneFontFamily,
                    fontSize = titleSize,
                    lineHeight = titleSize * 1.02f,
                    letterSpacing = 6.sp,
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to TacticalAmberDeep,
                            (sheenProgress - 0.18f).coerceIn(0f, 1f) to TacticalGold,
                            sheenProgress.coerceIn(0f, 1f) to Color(0xFFFFF8E1),
                            (sheenProgress + 0.18f).coerceIn(0f, 1f) to TacticalGoldBright,
                            1.0f to TacticalAmberDeep
                        )
                    ),
                    shadow = Shadow(
                        color = Color(0xAAFFB300),
                        offset = Offset(0f, 2f),
                        blurRadius = 18f
                    )
                )
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Crisp tactical subtitle bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(2.dp)
                    .background(TacticalGold)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(TacticalObsidian.copy(alpha = 0.72f))
                    .border(1.dp, TacticalGold.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 12.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "BATTLE ROYALE",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = subtitleSize,
                    letterSpacing = 4.sp,
                    color = TextPrimary
                )
            }
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(2.dp)
                    .background(TacticalGold)
            )
        }
    }
}

/**
 * Floating golden embers overlay adding AAA cinematic depth to splash & menu screens.
 */
@Composable
fun EmberParticlesOverlay(
    modifier: Modifier = Modifier,
    count: Int = 24
) {
    val embers = remember {
        val rng = Random(991)
        List(count) {
            floatArrayOf(
                rng.nextFloat(), // x norm
                rng.nextFloat(), // y seed
                1.5f + rng.nextFloat() * 3.0f, // radius px
                0.15f + rng.nextFloat() * 0.4f, // speed
                0.35f + rng.nextFloat() * 0.55f // alpha
            )
        }
    }
    val infinite = rememberInfiniteTransition(label = "embers")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ember_phase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        for (e in embers) {
            val y = ((e[1] - phase * e[3] * 2.2f) % 1f + 1f) % 1f
            val x = (e[0] + kotlin.math.sin((phase + e[1]) * 6.28f) * 0.025f).coerceIn(0f, 1f)
            val color = if (e[2] > 3.2f) TacticalGoldBright else TacticalGold
            drawCircle(
                color = color.copy(alpha = e[4] * (0.4f + 0.6f * y)),
                radius = e[2] * density,
                center = Offset(x * size.width, y * size.height)
            )
        }
    }
}

@Composable
fun TacticalMenuButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    subtitle: String? = null,
    height: Dp = if (primary) 60.dp else 48.dp
) {
    val shape = RoundedCornerShape(8.dp)
    val bgBrush = if (primary) {
        Brush.horizontalGradient(listOf(TacticalGoldBright, TacticalGold, TacticalAmberDeep))
    } else {
        Brush.horizontalGradient(
            listOf(
                TacticalSlateMid.copy(alpha = 0.90f),
                TacticalSlateDark.copy(alpha = 0.80f)
            )
        )
    }
    val borderColor = if (primary) Color(0xFFFFF3C4) else TacticalSteelBorder.copy(alpha = 0.85f)
    val contentColor = if (primary) TacticalObsidian else TextPrimary
    val accentColor = if (primary) TacticalObsidian else TacticalGold

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(bgBrush)
            .border(if (primary) 1.5.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(if (primary) 26.dp else 20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (primary) 19.sp else 15.sp,
                letterSpacing = 1.6.sp,
                color = contentColor,
                maxLines = 1
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }
        }
        // Subtle chevron notch indicator
        Canvas(modifier = Modifier.size(10.dp)) {
            val path = Path().apply {
                moveTo(2f, 1f)
                lineTo(size.width - 1f, size.height * 0.5f)
                lineTo(2f, size.height - 1f)
            }
            drawPath(
                path = path,
                color = accentColor.copy(alpha = 0.85f),
                style = Stroke(width = 2.4f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun TacticalCard(
    modifier: Modifier = Modifier,
    accent: Color = TacticalGold,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(TacticalSlateDark.copy(alpha = 0.88f))
            .border(1.dp, TacticalSteelBorder.copy(alpha = 0.75f), shape)
    ) {
        // Top thin accent bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(accent, accent.copy(alpha = 0.2f), Color.Transparent)
                    )
                )
        )
        content()
    }
}

@Composable
fun TacticalStatTile(
    label: String,
    value: String,
    accent: Color = TacticalGold,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(TacticalSlateMid.copy(alpha = 0.7f))
            .border(1.dp, TacticalSteelBorder.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontFamily = RussoOneFontFamily,
            fontSize = 22.sp,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            letterSpacing = 1.sp
        )
    }
}
