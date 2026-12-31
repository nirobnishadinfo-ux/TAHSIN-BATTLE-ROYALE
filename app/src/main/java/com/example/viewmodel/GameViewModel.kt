package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.GamePreferences
import com.example.data.GameSettings
import com.example.data.HudSnapshot
import com.example.data.PlayerStats
import com.example.data.ScreenState
import com.example.engine.GameSimulation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = GamePreferences(application)
    val soundEngine = SoundEngine(application)

    private val _screen = MutableStateFlow(ScreenState.SPLASH)
    val screen: StateFlow<ScreenState> = _screen.asStateFlow()

    private val _settings = MutableStateFlow(prefs.loadSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _stats = MutableStateFlow(prefs.loadStats())
    val stats: StateFlow<PlayerStats> = _stats.asStateFlow()

    private val _splashProgress = MutableStateFlow(0f)
    val splashProgress: StateFlow<Float> = _splashProgress.asStateFlow()

    private val _splashStatusIndex = MutableStateFlow(0)
    val splashStatusIndex: StateFlow<Int> = _splashStatusIndex.asStateFlow()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    val simulation = GameSimulation(
        soundEngine = soundEngine,
        onMatchEnded = { won, kills, damage ->
            val updated = prefs.recordMatchResult(won, kills, damage)
            _stats.value = updated
        }
    ).also {
        it.settings = _settings.value
        soundEngine.soundEnabled = _settings.value.soundEnabled
        soundEngine.vibrationEnabled = _settings.value.vibrationEnabled
    }

    init {
        runSplashSequence()
    }

    private fun runSplashSequence() {
        viewModelScope.launch {
            val steps = 60
            for (i in 1..steps) {
                delay(42L)
                val p = i.toFloat() / steps
                _splashProgress.value = p
                _splashStatusIndex.value = when {
                    p < 0.22f -> 0
                    p < 0.44f -> 1
                    p < 0.64f -> 2
                    p < 0.80f -> 3
                    p < 0.94f -> 4
                    else -> 5
                }
            }
            delay(280L)
            if (_screen.value == ScreenState.SPLASH) {
                _screen.value = ScreenState.MAIN_MENU
            }
        }
    }

    fun startNewMatch() {
        soundEngine.playUiClick()
        simulation.resetMatch(_settings.value)
        _hud.value = simulation.snapshotHud()
        _screen.value = ScreenState.GAMEPLAY
    }

    fun navigateTo(dest: ScreenState) {
        soundEngine.playUiClick()
        if (dest != ScreenState.GAMEPLAY) {
            simulation.setPaused(false)
        }
        _screen.value = dest
    }

    fun goBackToMenu() {
        soundEngine.playUiClick()
        _screen.value = ScreenState.MAIN_MENU
    }

    fun togglePause() {
        soundEngine.playUiClick()
        val nowPaused = simulation.phase != com.example.data.MatchPhase.PAUSED
        simulation.setPaused(nowPaused)
        _hud.value = simulation.snapshotHud()
    }

    fun pushHudSnapshot() {
        _hud.value = simulation.snapshotHud()
    }

    fun updateSettings(newSettings: GameSettings) {
        _settings.value = newSettings
        prefs.saveSettings(newSettings)
        simulation.settings = newSettings
        soundEngine.soundEnabled = newSettings.soundEnabled
        soundEngine.vibrationEnabled = newSettings.vibrationEnabled
    }

    fun resetPlayerStats() {
        soundEngine.playUiClick()
        _stats.value = prefs.resetStats()
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}
