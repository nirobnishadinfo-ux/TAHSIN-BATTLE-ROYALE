package com.example.data

import android.content.Context

class GamePreferences(context: Context) {
    private val prefs = context.getSharedPreferences("tahsin_br_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): GameSettings {
        val qualityName = prefs.getString(KEY_GRAPHICS, GraphicsQuality.MEDIUM.name)
        val quality = runCatching { GraphicsQuality.valueOf(qualityName ?: "") }
            .getOrDefault(GraphicsQuality.MEDIUM)
        return GameSettings(
            graphicsQuality = quality,
            sensitivity = prefs.getFloat(KEY_SENSITIVITY, 1.0f).coerceIn(0.4f, 2.0f),
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true),
            invertY = prefs.getBoolean(KEY_INVERT_Y, false),
            autoPickup = prefs.getBoolean(KEY_AUTO_PICKUP, true),
            showFps = prefs.getBoolean(KEY_SHOW_FPS, false),
            botCount = prefs.getInt(KEY_BOT_COUNT, 11).coerceIn(5, 15)
        )
    }

    fun saveSettings(settings: GameSettings) {
        prefs.edit()
            .putString(KEY_GRAPHICS, settings.graphicsQuality.name)
            .putFloat(KEY_SENSITIVITY, settings.sensitivity)
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .putBoolean(KEY_VIBRATION, settings.vibrationEnabled)
            .putBoolean(KEY_INVERT_Y, settings.invertY)
            .putBoolean(KEY_AUTO_PICKUP, settings.autoPickup)
            .putBoolean(KEY_SHOW_FPS, settings.showFps)
            .putInt(KEY_BOT_COUNT, settings.botCount)
            .apply()
    }

    fun loadStats(): PlayerStats {
        return PlayerStats(
            playerName = "TAHSIN",
            matchesPlayed = prefs.getInt(KEY_MATCHES, 0),
            wins = prefs.getInt(KEY_WINS, 0),
            kills = prefs.getInt(KEY_KILLS, 0),
            deaths = prefs.getInt(KEY_DEATHS, 0),
            bestKills = prefs.getInt(KEY_BEST_KILLS, 0),
            totalDamage = prefs.getInt(KEY_DAMAGE, 0)
        )
    }

    fun recordMatchResult(won: Boolean, kills: Int, damageDealt: Int): PlayerStats {
        val current = loadStats()
        val updated = current.copy(
            matchesPlayed = current.matchesPlayed + 1,
            wins = current.wins + if (won) 1 else 0,
            kills = current.kills + kills,
            deaths = current.deaths + if (won) 0 else 1,
            bestKills = maxOf(current.bestKills, kills),
            totalDamage = current.totalDamage + damageDealt
        )
        prefs.edit()
            .putInt(KEY_MATCHES, updated.matchesPlayed)
            .putInt(KEY_WINS, updated.wins)
            .putInt(KEY_KILLS, updated.kills)
            .putInt(KEY_DEATHS, updated.deaths)
            .putInt(KEY_BEST_KILLS, updated.bestKills)
            .putInt(KEY_DAMAGE, updated.totalDamage)
            .apply()
        return updated
    }

    fun resetStats(): PlayerStats {
        prefs.edit()
            .putInt(KEY_MATCHES, 0)
            .putInt(KEY_WINS, 0)
            .putInt(KEY_KILLS, 0)
            .putInt(KEY_DEATHS, 0)
            .putInt(KEY_BEST_KILLS, 0)
            .putInt(KEY_DAMAGE, 0)
            .apply()
        return PlayerStats()
    }

    private companion object {
        const val KEY_GRAPHICS = "graphics"
        const val KEY_SENSITIVITY = "sensitivity"
        const val KEY_SOUND = "sound"
        const val KEY_VIBRATION = "vibration"
        const val KEY_INVERT_Y = "invert_y"
        const val KEY_AUTO_PICKUP = "auto_pickup"
        const val KEY_SHOW_FPS = "show_fps"
        const val KEY_BOT_COUNT = "bot_count"
        const val KEY_MATCHES = "matches"
        const val KEY_WINS = "wins"
        const val KEY_KILLS = "kills"
        const val KEY_DEATHS = "deaths"
        const val KEY_BEST_KILLS = "best_kills"
        const val KEY_DAMAGE = "damage"
    }
}
