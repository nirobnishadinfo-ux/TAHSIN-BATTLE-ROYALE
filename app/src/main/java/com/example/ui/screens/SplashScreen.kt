package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.EmberParticlesOverlay
import com.example.ui.components.TahsinBackdropImage
import com.example.ui.components.TahsinLogo
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.TacticalAmberDeep
import com.example.ui.theme.TacticalGold
import com.example.ui.theme.TacticalGoldBright
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSteelBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SplashScreen(
    progress: Float,
    statusIndex: Int
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val logoScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.78f,
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "logo_scale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(650),
        label = "logo_alpha"
    )
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(160, easing = LinearEasing),
        label = "splash_bar"
    )

    val infinite = rememberInfiniteTransition(label = "bg_kenburns")
    val bgZoom by infinite.animateFloat(
        initialValue = 1.02f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing)),
        label = "bg_zoom"
    )

    val statusText = when (statusIndex) {
        0 -> stringResource(R.string.loading_initializing)
        1 -> stringResource(R.string.loading_terrain)
        2 -> stringResource(R.string.loading_buildings)
        3 -> stringResource(R.string.loading_loot)
        4 -> stringResource(R.string.loading_bots)
        else -> stringResource(R.string.loading_ready)
    }

    Box(modifier = Modifier.fillMaxSize().background(TacticalObsidian)) {
        // Original 3D Battle Royale Island Splash Art with slow cinematic zoom
        TahsinBackdropImage(
            resId = R.drawable.img_splash_island_1798653205992,
            contentDescription = stringResource(R.string.cd_splash_bg),
            scale = bgZoom
        )

        // Cinematic dark vignette gradient for crisp readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x66090D14),
                        0.45f to Color(0x33090D14),
                        0.78f to Color(0xBB090D14),
                        1.0f to Color(0xF2090D14)
                    )
                )
        )

        // Rising golden ember particles
        EmberParticlesOverlay(count = 26)

        // Top tactical badge
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(TacticalObsidian.copy(alpha = 0.65f))
                .border(1.dp, TacticalGold.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = "v1.0  •  OFFLINE 3D EDITION",
                fontFamily = ChakraPetchFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                color = TacticalGoldBright
            )
        }

        // Center Hero TAHSIN Logo
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 24.dp)
                .alpha(logoAlpha)
                .graphicsLayer {
                    scaleX = logoScale
                    scaleY = logoScale
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TahsinLogo(
                titleSize = 72.sp,
                subtitleSize = 20.sp,
                centered = true
            )
        }

        // Bottom Tactical Loading Progress Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .fillMaxWidth(0.68f)
                .padding(bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusText,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    letterSpacing = 1.4.sp,
                    color = TextSecondary
                )
                Text(
                    text = "${(smoothProgress * 100).toInt()}%",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TacticalGoldBright
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(TacticalObsidian.copy(alpha = 0.85f))
                    .border(1.dp, TacticalSteelBorder, RoundedCornerShape(4.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(smoothProgress.coerceAtLeast(0.02f))
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(TacticalAmberDeep, TacticalGold, TacticalGoldBright)
                            )
                        )
                )
            }
            Text(
                text = "TIP: USE ARMORED SUVS TO OUTRUN THE SHRINKING SAFE ZONE",
                fontFamily = ChakraPetchFontFamily,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                color = TextPrimary.copy(alpha = 0.6f)
            )
        }
    }
}
