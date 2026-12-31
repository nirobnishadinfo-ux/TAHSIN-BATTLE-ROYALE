package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MatchPhase
import com.example.data.ScreenState
import com.example.engine.BattleRoyale3DViewport
import com.example.ui.components.TacticalHudOverlay
import com.example.ui.components.TouchControlsOverlay
import com.example.ui.screens.HowToPlayScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MatchResultOverlay
import com.example.ui.screens.PauseOverlay
import com.example.ui.screens.PlayerProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.TahsinBattleRoyaleTheme
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        setContent {
            TahsinBattleRoyaleTheme {
                TahsinBattleRoyaleApp(viewModel = gameViewModel)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onPause() {
        super.onPause()
        if (gameViewModel.screen.value == ScreenState.GAMEPLAY &&
            gameViewModel.simulation.phase == MatchPhase.ACTIVE
        ) {
            gameViewModel.simulation.setPaused(true)
            gameViewModel.pushHudSnapshot()
        }
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun TahsinBattleRoyaleApp(viewModel: GameViewModel) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val splashProgress by viewModel.splashProgress.collectAsStateWithLifecycle()
    val splashStatusIndex by viewModel.splashStatusIndex.collectAsStateWithLifecycle()
    val hud by viewModel.hud.collectAsStateWithLifecycle()

    Crossfade(
        targetState = screen,
        animationSpec = tween(durationMillis = 360),
        label = "screen_crossfade"
    ) { current ->
        when (current) {
            ScreenState.SPLASH -> {
                SplashScreen(
                    progress = splashProgress,
                    statusIndex = splashStatusIndex
                )
            }
            ScreenState.MAIN_MENU -> {
                MainMenuScreen(
                    stats = stats,
                    settings = settings,
                    onStartGame = { viewModel.startNewMatch() },
                    onOpenSettings = { viewModel.navigateTo(ScreenState.SETTINGS) },
                    onOpenHowToPlay = { viewModel.navigateTo(ScreenState.HOW_TO_PLAY) },
                    onOpenProfile = { viewModel.navigateTo(ScreenState.PLAYER_PROFILE) }
                )
            }
            ScreenState.SETTINGS -> {
                SettingsScreen(
                    settings = settings,
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onBack = { viewModel.goBackToMenu() }
                )
            }
            ScreenState.HOW_TO_PLAY -> {
                HowToPlayScreen(onBack = { viewModel.goBackToMenu() })
            }
            ScreenState.PLAYER_PROFILE -> {
                PlayerProfileScreen(
                    stats = stats,
                    onResetStats = { viewModel.resetPlayerStats() },
                    onBack = { viewModel.goBackToMenu() }
                )
            }
            ScreenState.GAMEPLAY -> {
                BackHandler {
                    if (hud.phase == MatchPhase.ACTIVE || hud.phase == MatchPhase.PAUSED) {
                        viewModel.togglePause()
                    } else {
                        viewModel.goBackToMenu()
                    }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    // Full-bleed hardware-accelerated 3D OpenGL ES world
                    BattleRoyale3DViewport(
                        sim = viewModel.simulation,
                        onHudTick = { viewModel.pushHudSnapshot() },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Safe-area aware HUD & multi-touch controls
                    if (hud.phase == MatchPhase.ACTIVE) {
                        TacticalHudOverlay(
                            hud = hud,
                            showFps = settings.showFps,
                            onSelectSlot = { viewModel.simulation.requestSelectSlot(it) },
                            onPause = { viewModel.togglePause() },
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        )
                        TouchControlsOverlay(
                            hud = hud,
                            sim = viewModel.simulation,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        )
                    }

                    // Match state overlays
                    when (hud.phase) {
                        MatchPhase.PAUSED -> PauseOverlay(
                            onResume = { viewModel.togglePause() },
                            onRestart = { viewModel.startNewMatch() },
                            onMainMenu = { viewModel.goBackToMenu() }
                        )
                        MatchPhase.VICTORY -> MatchResultOverlay(
                            victory = true,
                            hud = hud,
                            onPlayAgain = { viewModel.startNewMatch() },
                            onMainMenu = { viewModel.goBackToMenu() }
                        )
                        MatchPhase.DEFEAT -> MatchResultOverlay(
                            victory = false,
                            hud = hud,
                            onPlayAgain = { viewModel.startNewMatch() },
                            onMainMenu = { viewModel.goBackToMenu() }
                        )
                        MatchPhase.ACTIVE -> Unit
                    }
                }
            }
        }
    }
}
