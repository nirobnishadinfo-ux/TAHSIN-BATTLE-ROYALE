package com.example.data

enum class ScreenState {
    SPLASH,
    MAIN_MENU,
    GAMEPLAY,
    SETTINGS,
    HOW_TO_PLAY,
    PLAYER_PROFILE
}

enum class GraphicsQuality(val label: String, val renderScale: Float, val drawDistance: Float, val maxParticles: Int) {
    LOW("LOW", 0.72f, 185f, 48),
    MEDIUM("MEDIUM", 0.88f, 250f, 96),
    HIGH("HIGH", 1.0f, 340f, 160)
}

enum class WeaponType(
    val displayName: String,
    val shortName: String,
    val damage: Float,
    val headshotMultiplier: Float,
    val fireInterval: Float,
    val magSize: Int,
    val reloadTime: Float,
    val spreadDeg: Float,
    val adsSpreadDeg: Float,
    val range: Float,
    val pellets: Int,
    val recoilKick: Float,
    val colorHex: Long
) {
    PISTOL(
        displayName = "P9 TACTICAL",
        shortName = "P9",
        damage = 19f,
        headshotMultiplier = 1.6f,
        fireInterval = 0.24f,
        magSize = 15,
        reloadTime = 1.35f,
        spreadDeg = 2.6f,
        adsSpreadDeg = 0.9f,
        range = 85f,
        pellets = 1,
        recoilKick = 0.65f,
        colorHex = 0xFFB0BEC5
    ),
    ASSAULT_RIFLE(
        displayName = "M4-TAHSIN AR",
        shortName = "M4-AR",
        damage = 25f,
        headshotMultiplier = 1.8f,
        fireInterval = 0.115f,
        magSize = 30,
        reloadTime = 1.85f,
        spreadDeg = 2.4f,
        adsSpreadDeg = 0.55f,
        range = 165f,
        pellets = 1,
        recoilKick = 0.85f,
        colorHex = 0xFFFFB300
    ),
    SMG(
        displayName = "VIPER SMG",
        shortName = "VIPER",
        damage = 17f,
        headshotMultiplier = 1.5f,
        fireInterval = 0.072f,
        magSize = 36,
        reloadTime = 1.55f,
        spreadDeg = 3.8f,
        adsSpreadDeg = 1.3f,
        range = 95f,
        pellets = 1,
        recoilKick = 0.55f,
        colorHex = 0xFF26C6DA
    ),
    SHOTGUN(
        displayName = "BREACHER SG",
        shortName = "SG-12",
        damage = 16f,
        headshotMultiplier = 1.45f,
        fireInterval = 0.72f,
        magSize = 6,
        reloadTime = 2.1f,
        spreadDeg = 8.2f,
        adsSpreadDeg = 5.4f,
        range = 42f,
        pellets = 6,
        recoilKick = 2.4f,
        colorHex = 0xFFFF7043
    ),
    SNIPER(
        displayName = "HAWK .338",
        shortName = "HAWK",
        damage = 78f,
        headshotMultiplier = 2.1f,
        fireInterval = 1.08f,
        magSize = 5,
        reloadTime = 2.4f,
        spreadDeg = 3.0f,
        adsSpreadDeg = 0.15f,
        range = 250f,
        pellets = 1,
        recoilKick = 3.1f,
        colorHex = 0xFFAB47BC
    )
}

enum class LootKind(val label: String) {
    WEAPON_AR("M4-AR"),
    WEAPON_SMG("VIPER SMG"),
    WEAPON_SHOTGUN("SG-12"),
    WEAPON_SNIPER("HAWK .338"),
    AMMO("AMMO PACK"),
    MEDKIT("MEDKIT"),
    ARMOR("KEVLAR VEST")
}

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val sensitivity: Float = 1.0f,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val invertY: Boolean = false,
    val autoPickup: Boolean = true,
    val showFps: Boolean = false,
    val botCount: Int = 11
)

data class PlayerStats(
    val playerName: String = "TAHSIN",
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val kills: Int = 0,
    val deaths: Int = 0,
    val bestKills: Int = 0,
    val totalDamage: Int = 0
) {
    val kdRatio: Float
        get() = if (deaths <= 0) kills.toFloat() else kills.toFloat() / deaths.toFloat()

    val winRatePercent: Int
        get() = if (matchesPlayed <= 0) 0 else ((wins * 100f) / matchesPlayed).toInt()

    val rankTitle: String
        get() = when {
            wins >= 15 || kills >= 150 -> "GRANDMASTER"
            wins >= 8 || kills >= 80 -> "APEX COMMANDER"
            wins >= 4 || kills >= 40 -> "STRIKE CAPTAIN"
            wins >= 2 || kills >= 20 -> "VETERAN"
            kills >= 5 -> "OPERATOR"
            else -> "RECRUIT"
        }

    val level: Int
        get() = 1 + (matchesPlayed * 2 + kills + wins * 5) / 8
}

data class KillFeedEntry(
    val id: Long,
    val killer: String,
    val victim: String,
    val weaponShort: String,
    val playerInvolved: Boolean,
    val timeRemaining: Float
)

data class MinimapDot(
    val x: Float,
    val z: Float,
    val type: Int // 0 = loot, 1 = vehicle, 2 = firing enemy
)

data class HudWeaponSlot(
    val weapon: WeaponType,
    val inMag: Int,
    val reserve: Int
)

enum class MatchPhase {
    ACTIVE,
    PAUSED,
    VICTORY,
    DEFEAT
}

data class HudSnapshot(
    val phase: MatchPhase = MatchPhase.ACTIVE,
    val aliveCount: Int = 12,
    val totalParticipants: Int = 12,
    val kills: Int = 0,
    val damageDealt: Int = 0,
    val placement: Int = 12,
    val survivalSeconds: Int = 0,
    val distanceMeters: Int = 0,
    val health: Float = 100f,
    val maxHealth: Float = 100f,
    val armor: Float = 25f,
    val maxArmor: Float = 100f,
    val medkits: Int = 1,
    val isHealing: Boolean = false,
    val healProgress: Float = 0f,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val isAds: Boolean = false,
    val isSprinting: Boolean = false,
    val inVehicle: Boolean = false,
    val vehicleSpeedKmh: Int = 0,
    val vehicleHp: Float = 100f,
    val nearVehicle: Boolean = false,
    val nearLootLabel: String? = null,
    val slots: List<HudWeaponSlot> = emptyList(),
    val activeSlot: Int = 0,
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerYawDeg: Float = 0f,
    val zoneX: Float = 0f,
    val zoneZ: Float = 0f,
    val zoneRadius: Float = 175f,
    val nextZoneX: Float = 0f,
    val nextZoneZ: Float = 0f,
    val nextZoneRadius: Float = 110f,
    val zoneShrinking: Boolean = false,
    val zoneTimerSec: Int = 30,
    val zoneStage: Int = 1,
    val outsideZone: Boolean = false,
    val crosshairSpread: Float = 10f,
    val hitMarkerAlpha: Float = 0f,
    val hitMarkerKill: Boolean = false,
    val damageFlashAlpha: Float = 0f,
    val damageDirDeg: Float = 0f,
    val pickupToast: String? = null,
    val fps: Int = 60,
    val killFeed: List<KillFeedEntry> = emptyList(),
    val minimapDots: List<MinimapDot> = emptyList()
)
