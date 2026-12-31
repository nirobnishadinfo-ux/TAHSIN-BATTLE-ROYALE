package com.example.engine

import com.example.audio.SoundEngine
import com.example.data.GameSettings
import com.example.data.HudSnapshot
import com.example.data.HudWeaponSlot
import com.example.data.KillFeedEntry
import com.example.data.LootKind
import com.example.data.MatchPhase
import com.example.data.MinimapDot
import com.example.data.WeaponType
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class WeaponSlotState(
    var weapon: WeaponType,
    var inMag: Int,
    var reserve: Int
)

class Combatant(
    val id: Int,
    val name: String,
    val isPlayer: Boolean,
    var x: Float,
    var y: Float,
    var z: Float,
    var yawDeg: Float,
    val shirtColor: FloatArray
) {
    var vx = 0f
    var vy = 0f
    var vz = 0f
    var grounded = true
    var health = 100f
    var maxHealth = 100f
    var armor = if (isPlayer) 35f else 20f
    var maxArmor = 100f
    var alive = true
    var kills = 0
    var damageDealt = 0
    var medkits = if (isPlayer) 1 else 0
    var walkPhase = 0f
    var moveSpeed = 0f
    var muzzleFlashTimer = 0f
    var recoilTimer = 0f
    var hurtFlashTimer = 0f
    var lastShotTime = -10f
    var fireCooldown = 0f
    var reloadTimer = 0f
    var healTimer = 0f
    var vehicleIndex = -1
    var activeSlot = 0
    val slots = mutableListOf<WeaponSlotState>()

    // AI brain fields
    var aiTargetX = 0f
    var aiTargetZ = 0f
    var aiRetargetTimer = 0f
    var aiStrafeDir = 1f
    var aiStrafeTimer = 0f
    var aiReactionTimer = 0f
    var aiTargetId = -1

    val currentWeapon: WeaponSlotState
        get() = slots.getOrElse(activeSlot) { slots.first() }
}

class WorldVehicle(
    val id: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var yawDeg: Float,
    var pitchDeg: Float,
    val bodyColor: FloatArray
) {
    var speed = 0f
    var wheelSpin = 0f
    var health = 100f
    var driverId = -1
}

class WorldLoot(
    val id: Int,
    val kind: LootKind,
    val x: Float,
    val y: Float,
    val z: Float,
    var collected: Boolean = false
)

class TracerFX(
    var x1: Float, var y1: Float, var z1: Float,
    var x2: Float, var y2: Float, var z2: Float,
    var r: Float, var g: Float, var b: Float,
    var life: Float,
    var maxLife: Float
)

class ParticleFX(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var r: Float, var g: Float, var b: Float,
    var size: Float,
    var life: Float,
    var maxLife: Float
)

/**
 * Authoritative 3D battle royale gameplay simulation.
 * Thread-safe input volatile fields let Compose UI drive movement cleanly while
 * the OpenGL render loop steps physics at smooth delta times.
 */
class GameSimulation(
    private val soundEngine: SoundEngine? = null,
    private val onMatchEnded: ((won: Boolean, kills: Int, damage: Int) -> Unit)? = null
) {
    @Volatile var settings: GameSettings = GameSettings()

    // Live player input (set from Compose multi-touch controls)
    @Volatile var moveInputX: Float = 0f
    @Volatile var moveInputY: Float = 0f // +1 forward, -1 backward
    @Volatile var firingInput: Boolean = false
    @Volatile var adsInput: Boolean = false
    @Volatile var steerLeftInput: Boolean = false
    @Volatile var steerRightInput: Boolean = false
    @Volatile var gasInput: Boolean = false
    @Volatile var brakeInput: Boolean = false

    @Volatile private var pendingJump = false
    @Volatile private var pendingReload = false
    @Volatile private var pendingHeal = false
    @Volatile private var pendingInteract = false
    @Volatile private var pendingLoot = false
    @Volatile private var pendingSlot = -1
    @Volatile private var pendingYawDelta = 0f
    @Volatile private var pendingPitchDelta = 0f

    // Camera state owned by simulation thread
    var camYawDeg = 0f
    var camPitchDeg = 14f
    var camRecoilPitch = 0f
    var screenShake = 0f
    var adsBlend = 0f

    // World entities
    var phase: MatchPhase = MatchPhase.ACTIVE
    var matchTime = 0f
    var distanceTraveled = 0f
    var fpsEstimate = 60

    lateinit var player: Combatant
    val combatants = mutableListOf<Combatant>()
    val vehicles = mutableListOf<WorldVehicle>()
    val lootItems = mutableListOf<WorldLoot>()
    val tracers = mutableListOf<TracerFX>()
    val particles = mutableListOf<ParticleFX>()
    val killFeed = mutableListOf<KillFeedEntry>()

    // Shrinking Safe Zone
    var zoneX = 0f
    var zoneZ = 0f
    var zoneRadius = 152f
    var startZoneX = 0f
    var startZoneZ = 0f
    var startZoneRadius = 152f
    var nextZoneX = 0f
    var nextZoneZ = 0f
    var nextZoneRadius = 96f
    var zoneStage = 1
    var zoneShrinking = false
    var zoneTimer = 24f
    var zonePhaseDuration = 24f

    // Hit/damage feedback
    private var hitMarkerTimer = 0f
    private var hitMarkerKill = false
    private var damageFlashTimer = 0f
    private var damageDirDeg = 0f
    private var pickupToast: String? = null
    private var pickupToastTimer = 0f
    private var nextKillFeedId = 1L
    private var nextLootId = 1
    private var matchEndNotified = false
    private var finalPlacement = 12
    private var rng = Random(System.currentTimeMillis())
    private val tmpXZ = FloatArray(2)

    private val botCallsigns = listOf(
        "VIPER_07", "GHOST_X", "FALCON", "REAPER", "COBRA",
        "SHADOW", "TITAN", "NOVA", "BLITZ", "SPECTRE",
        "JACKAL", "RAVEN", "WOLF", "KRAKEN", "PHANTOM"
    )

    private val botUniformColors = listOf(
        floatArrayOf(0.58f, 0.22f, 0.20f, 1f),
        floatArrayOf(0.28f, 0.36f, 0.44f, 1f),
        floatArrayOf(0.42f, 0.44f, 0.28f, 1f),
        floatArrayOf(0.48f, 0.30f, 0.42f, 1f),
        floatArrayOf(0.32f, 0.32f, 0.34f, 1f)
    )

    init {
        resetMatch()
    }

    fun requestJump() { pendingJump = true }
    fun requestReload() { pendingReload = true }
    fun requestHeal() { pendingHeal = true }
    fun requestInteractVehicle() { pendingInteract = true }
    fun requestPickupLoot() { pendingLoot = true }
    fun requestSelectSlot(index: Int) { pendingSlot = index }

    fun addLookDelta(dxDeg: Float, dyDeg: Float) {
        synchronized(this) {
            pendingYawDelta += dxDeg
            pendingPitchDelta += dyDeg
        }
    }

    fun setPaused(paused: Boolean) {
        if (phase == MatchPhase.ACTIVE && paused) phase = MatchPhase.PAUSED
        else if (phase == MatchPhase.PAUSED && !paused) phase = MatchPhase.ACTIVE
    }

    @Synchronized
    fun resetMatch(newSettings: GameSettings = settings) {
        settings = newSettings
        rng = Random(System.currentTimeMillis())
        phase = MatchPhase.ACTIVE
        matchTime = 0f
        distanceTraveled = 0f
        matchEndNotified = false
        hitMarkerTimer = 0f
        damageFlashTimer = 0f
        pickupToast = null
        pickupToastTimer = 0f
        camRecoilPitch = 0f
        screenShake = 0f
        adsBlend = 0f

        combatants.clear()
        vehicles.clear()
        lootItems.clear()
        tracers.clear()
        particles.clear()
        killFeed.clear()

        // Spawn Player "TAHSIN" near South Central road overlooking plaza & armored SUV
        val px = 0f
        val pz = 42f
        val py = IslandWorld.terrainHeight(px, pz)
        player = Combatant(
            id = 0,
            name = "TAHSIN",
            isPlayer = true,
            x = px, y = py, z = pz,
            yawDeg = 0f,
            shirtColor = floatArrayOf(0.95f, 0.68f, 0.14f, 1f) // Signature TAHSIN Amber Gold accent
        ).apply {
            slots.add(WeaponSlotState(WeaponType.ASSAULT_RIFLE, WeaponType.ASSAULT_RIFLE.magSize, 120))
            slots.add(WeaponSlotState(WeaponType.SHOTGUN, WeaponType.SHOTGUN.magSize, 24))
            activeSlot = 0
        }
        combatants.add(player)
        camYawDeg = 0f
        camPitchDeg = 13f

        // Spawn AI bots around island perimeter/compounds
        val botCount = settings.botCount.coerceIn(5, 15)
        for (i in 0 until botCount) {
            val angle = (i.toFloat() / botCount) * (Math.PI.toFloat() * 2f) + rng.nextFloat() * 0.25f
            val dist = 54f + rng.nextFloat() * 68f
            var bx = cos(angle) * dist
            var bz = sin(angle) * dist
            // Keep bots off player's immediate spawn
            if (Math3D.distXZ(bx, bz, px, pz) < 34f) {
                bz = -abs(bz) - 24f
            }
            IslandWorld.resolveCollisions(bx, bz, 1.2f, tmpXZ)
            bx = tmpXZ[0]; bz = tmpXZ[1]
            val by = IslandWorld.terrainHeight(bx, bz)
            val bot = Combatant(
                id = i + 1,
                name = botCallsigns[i % botCallsigns.size],
                isPlayer = false,
                x = bx, y = by, z = bz,
                yawDeg = rng.nextFloat() * 360f,
                shirtColor = botUniformColors[i % botUniformColors.size]
            ).apply {
                val primary = when (i % 4) {
                    0 -> WeaponType.ASSAULT_RIFLE
                    1 -> WeaponType.SMG
                    2 -> WeaponType.SHOTGUN
                    else -> WeaponType.PISTOL
                }
                slots.add(WeaponSlotState(primary, primary.magSize, primary.magSize * 4))
                aiTargetX = (rng.nextFloat() - 0.5f) * 80f
                aiTargetZ = (rng.nextFloat() - 0.5f) * 80f
                aiRetargetTimer = 1f + rng.nextFloat() * 3f
            }
            combatants.add(bot)
        }
        finalPlacement = combatants.size

        // Spawn drivable vehicles
        IslandWorld.vehicleSpawns.forEachIndexed { idx, sp ->
            val vy = IslandWorld.terrainHeight(sp.x, sp.z)
            vehicles.add(WorldVehicle(idx, sp.x, vy, sp.z, sp.yawDeg, 0f, sp.bodyColor))
        }

        // Spawn tactical loot across island
        nextLootId = 1
        val pool = listOf(
            LootKind.WEAPON_AR,
            LootKind.WEAPON_SMG,
            LootKind.WEAPON_SHOTGUN,
            LootKind.WEAPON_SNIPER,
            LootKind.AMMO,
            LootKind.AMMO,
            LootKind.MEDKIT,
            LootKind.MEDKIT,
            LootKind.ARMOR
        )
        IslandWorld.lootSpawnPoints.forEachIndexed { idx, (lx, lz) ->
            val kind = if (idx == 0) LootKind.WEAPON_SNIPER else pool[(idx + rng.nextInt(pool.size)) % pool.size]
            val ly = IslandWorld.terrainHeight(lx, lz)
            lootItems.add(WorldLoot(nextLootId++, kind, lx, ly, lz))
        }

        // Initialize shrinking safe zone
        zoneX = 0f; zoneZ = 0f; zoneRadius = 154f
        startZoneX = 0f; startZoneZ = 0f; startZoneRadius = 154f
        zoneStage = 1
        zoneShrinking = false
        zoneTimer = 20f
        zonePhaseDuration = 20f
        val nextAngle = rng.nextFloat() * Math.PI.toFloat() * 2f
        val nextOff = 18f + rng.nextFloat() * 28f
        nextZoneX = cos(nextAngle) * nextOff
        nextZoneZ = sin(nextAngle) * nextOff
        nextZoneRadius = 92f

        // Reset transient input flags
        moveInputX = 0f; moveInputY = 0f
        firingInput = false; adsInput = false
        steerLeftInput = false; steerRightInput = false
        gasInput = false; brakeInput = false
        pendingJump = false; pendingReload = false; pendingHeal = false
        pendingInteract = false; pendingLoot = false; pendingSlot = -1
        pendingYawDelta = 0f; pendingPitchDelta = 0f
    }

    @Synchronized
    fun step(rawDt: Float) {
        if (phase == MatchPhase.PAUSED) return
        val dt = rawDt.coerceIn(0.001f, 0.05f)

        // Animate effects even after match end for dramatic finish
        updateEffects(dt)

        if (phase != MatchPhase.ACTIVE) {
            // Gentle slow orbit around player on victory/defeat
            camYawDeg = Math3D.normalizeAngleDeg(camYawDeg + 18f * dt)
            return
        }

        matchTime += dt
        updateSafeZone(dt)

        // Apply queued camera look
        camYawDeg = Math3D.normalizeAngleDeg(camYawDeg + pendingYawDelta)
        val pitchSign = if (settings.invertY) -1f else 1f
        camPitchDeg = Math3D.clamp(camPitchDeg + pendingPitchDelta * pitchSign, -22f, 48f)
        pendingYawDelta = 0f
        pendingPitchDelta = 0f

        camRecoilPitch = Math3D.lerp(camRecoilPitch, 0f, (dt * 12f).coerceAtMost(1f))
        screenShake = (screenShake - dt * 4.5f).coerceAtLeast(0f)
        adsBlend = Math3D.lerp(adsBlend, if (adsInput && player.vehicleIndex < 0) 1f else 0f, (dt * 12f).coerceAtMost(1f))

        if (player.alive) {
            updatePlayer(dt)
        }

        for (c in combatants) {
            if (!c.isPlayer && c.alive) {
                updateBot(c, dt)
            }
            updateCombatantCommon(c, dt)
        }

        updateVehicles(dt)
        updateKillFeed(dt)
        checkMatchEnd()
    }

    private fun updatePlayer(dt: Float) {
        // Weapon switching
        val reqSlot = pendingSlot
        pendingSlot = -1
        if (reqSlot in 0 until player.slots.size && reqSlot != player.activeSlot) {
            player.activeSlot = reqSlot
            player.reloadTimer = 0f
            player.healTimer = 0f
            soundEngine?.playUiClick()
        }

        // Vehicle enter / exit
        if (pendingInteract) {
            pendingInteract = false
            if (player.vehicleIndex >= 0) {
                exitVehicle(player)
            } else {
                val nearest = findNearestVehicle(player.x, player.z, 6.2f)
                if (nearest != null && nearest.driverId == -1) {
                    player.vehicleIndex = nearest.id
                    nearest.driverId = player.id
                    player.healTimer = 0f
                    player.reloadTimer = 0f
                    adsInput = false
                    showToast("DRIVING ARMORED SUV")
                    soundEngine?.playUiClick()
                }
            }
        }

        if (player.vehicleIndex >= 0) {
            // Driving mode skips foot movement
            pendingJump = false; pendingReload = false; pendingHeal = false; pendingLoot = false
            return
        }

        // Heal action
        if (pendingHeal) {
            pendingHeal = false
            if (player.medkits > 0 && player.health < player.maxHealth && player.healTimer <= 0f) {
                player.healTimer = 2.6f
                player.reloadTimer = 0f
                soundEngine?.playUiClick()
            }
        }

        // Reload action
        if (pendingReload) {
            pendingReload = false
            startReload(player)
        }

        // Loot pickup
        val nearLoot = findNearestLoot(player.x, player.z, 3.6f)
        if (nearLoot != null && (pendingLoot || (settings.autoPickup && shouldAutoPickup(nearLoot.kind)))) {
            pickupLoot(player, nearLoot)
        }
        pendingLoot = false

        // Movement relative to camera yaw
        val ix = moveInputX
        val iy = moveInputY
        val inputMag = sqrt(ix * ix + iy * iy).coerceAtMost(1f)
        val fwdX = Math3D.forwardX(camYawDeg)
        val fwdZ = Math3D.forwardZ(camYawDeg)
        val rightX = Math3D.rightX(camYawDeg)
        val rightZ = Math3D.rightZ(camYawDeg)

        val dirX = fwdX * iy + rightX * ix
        val dirZ = fwdZ * iy + rightZ * ix

        val isSprinting = inputMag > 0.82f && iy > 0.2f && !adsInput && player.healTimer <= 0f
        val maxSpeed = when {
            player.healTimer > 0f -> 3.0f
            adsInput -> 5.0f
            isSprinting -> 11.4f
            else -> 7.8f
        }
        val targetVx = dirX * maxSpeed * inputMag
        val targetVz = dirZ * maxSpeed * inputMag
        val accel = (dt * 12f).coerceAtMost(1f)
        player.vx = Math3D.lerp(player.vx, targetVx, accel)
        player.vz = Math3D.lerp(player.vz, targetVz, accel)

        // Character faces camera yaw when aiming/shooting, otherwise toward movement direction
        val targetYaw = if (adsInput || firingInput || inputMag < 0.12f) {
            camYawDeg
        } else {
            Math3D.normalizeAngleDeg(atan2(dirX, -dirZ) * Math3D.RAD_TO_DEG)
        }
        player.yawDeg = Math3D.lerpAngleDeg(player.yawDeg, targetYaw, (dt * 14f).coerceAtMost(1f))

        // Jump
        if (pendingJump) {
            pendingJump = false
            if (player.grounded) {
                player.vy = 8.4f
                player.grounded = false
            }
        }

        // Track movement distance
        val prevX = player.x
        val prevZ = player.z
        integrateCombatantPhysics(player, dt)
        distanceTraveled += Math3D.distXZ(prevX, prevZ, player.x, player.z)

        // Shooting
        if (firingInput && player.fireCooldown <= 0f && player.reloadTimer <= 0f && player.healTimer <= 0f) {
            val slot = player.currentWeapon
            if (slot.inMag > 0) {
                firePlayerWeapon()
            } else if (slot.reserve > 0) {
                startReload(player)
            }
        }
    }

    private fun firePlayerWeapon() {
        val slot = player.currentWeapon
        val w = slot.weapon
        slot.inMag--
        player.fireCooldown = w.fireInterval
        player.muzzleFlashTimer = 0.06f
        player.recoilTimer = 0.14f
        player.lastShotTime = matchTime
        camRecoilPitch = (camRecoilPitch + w.recoilKick * (if (adsInput) 0.55f else 1f)).coerceAtMost(6.5f)
        screenShake = (screenShake + w.recoilKick * 0.22f).coerceAtMost(1.0f)

        soundEngine?.playWeaponShot(w, 1.0f)

        // Compute crosshair world ray from third-person camera
        val camPos = computeCameraPosition()
        val pitchRad = (camPitchDeg - camRecoilPitch * 0.35f) * Math3D.DEG_TO_RAD
        val yawRad = camYawDeg * Math3D.DEG_TO_RAD
        val lookX = sin(yawRad) * cos(pitchRad)
        val lookY = -sin(pitchRad)
        val lookZ = -cos(yawRad) * cos(pitchRad)

        val muzzleX = player.x + Math3D.forwardX(player.yawDeg) * 0.85f + Math3D.rightX(player.yawDeg) * 0.32f
        val muzzleY = player.y + 1.48f
        val muzzleZ = player.z + Math3D.forwardZ(player.yawDeg) * 0.85f + Math3D.rightZ(player.yawDeg) * 0.32f

        val baseSpread = Math3D.lerp(w.spreadDeg, w.adsSpreadDeg, adsBlend) * Math3D.DEG_TO_RAD
        var anyHit = false
        var anyKill = false

        for (p in 0 until w.pellets) {
            val sx = (rng.nextFloat() - 0.5f) * 2f * baseSpread
            val sy = (rng.nextFloat() - 0.5f) * 2f * baseSpread
            var dx = lookX + sx * Math3D.rightX(camYawDeg)
            var dy = lookY + sy
            var dz = lookZ + sx * Math3D.rightZ(camYawDeg)
            val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-5f)
            dx /= len; dy /= len; dz /= len

            val envDist = IslandWorld.raycastEnvironment(camPos.x, camPos.y, camPos.z, dx, dy, dz, w.range)
            var bestDist = envDist
            var hitTarget: Combatant? = null
            var hitHead = false

            for (target in combatants) {
                if (!target.alive || target.id == player.id) continue
                val t = Math3D.rayIntersectCylinder(
                    camPos.x, camPos.y, camPos.z, dx, dy, dz,
                    target.x, target.z, 0.78f, target.y, target.y + 2.08f,
                    bestDist
                )
                if (t >= 0f && t < bestDist) {
                    bestDist = t
                    hitTarget = target
                    val hy = camPos.y + dy * t
                    hitHead = hy > target.y + 1.56f
                }
            }

            val endX = camPos.x + dx * bestDist
            val endY = camPos.y + dy * bestDist
            val endZ = camPos.z + dz * bestDist

            // Bright amber bullet tracer
            tracers.add(TracerFX(muzzleX, muzzleY, muzzleZ, endX, endY, endZ, 1f, 0.86f, 0.35f, 0.08f, 0.08f))

            if (hitTarget != null) {
                val dmg = w.damage * (if (hitHead) w.headshotMultiplier else 1f)
                val killed = applyDamage(hitTarget, player, dmg, w)
                anyHit = true
                if (killed) anyKill = true
                spawnBurst(endX, endY, endZ, 1.0f, 0.28f, 0.22f, if (hitHead) 8 else 5, 4.5f)
            } else if (bestDist < w.range - 0.5f) {
                // Dust spark on wall/terrain
                spawnBurst(endX, endY, endZ, 0.92f, 0.82f, 0.62f, 3, 2.8f)
            }
        }

        if (anyHit) {
            hitMarkerTimer = 0.22f
            hitMarkerKill = anyKill
            soundEngine?.playHit(anyKill)
        }

        if (slot.inMag <= 0 && slot.reserve > 0) {
            startReload(player)
        }
    }

    private fun updateBot(bot: Combatant, dt: Float) {
        val distToZone = Math3D.distXZ(bot.x, bot.z, nextZoneX, nextZoneZ)
        val outsideSafe = Math3D.distXZ(bot.x, bot.z, zoneX, zoneZ) > zoneRadius - 6f

        // Find nearest visible enemy (player or another bot!)
        var bestEnemy: Combatant? = null
        var bestEnemyDist = 66f
        for (other in combatants) {
            if (!other.alive || other.id == bot.id) continue
            val d = Math3D.distXZ(bot.x, bot.z, other.x, other.z)
            if (d < bestEnemyDist) {
                if (IslandWorld.hasLineOfSight(bot.x, bot.y + 1.4f, bot.z, other.x, other.y + 1.2f, other.z)) {
                    bestEnemyDist = d
                    bestEnemy = other
                }
            }
        }

        bot.aiStrafeTimer -= dt
        if (bot.aiStrafeTimer <= 0f) {
            bot.aiStrafeTimer = 1.1f + rng.nextFloat() * 1.8f
            bot.aiStrafeDir = if (rng.nextBoolean()) 1f else -1f
        }

        // Bot heals if wounded and safe
        if (bot.health < 45f && bot.medkits > 0 && bot.healTimer <= 0f && (bestEnemy == null || bestEnemyDist > 28f)) {
            bot.healTimer = 2.8f
        }

        var desiredX = bot.aiTargetX
        var desiredZ = bot.aiTargetZ
        var speed = 6.2f

        if (outsideSafe || (zoneShrinking && distToZone > nextZoneRadius * 0.9f)) {
            // Urgently rotate toward safe zone center
            desiredX = nextZoneX + (rng.nextFloat() - 0.5f) * 16f
            desiredZ = nextZoneZ + (rng.nextFloat() - 0.5f) * 16f
            speed = 8.4f
        } else if (bestEnemy != null) {
            bot.aiTargetId = bestEnemy.id
            val toX = bestEnemy.x - bot.x
            val toZ = bestEnemy.z - bot.z
            val lookYaw = Math3D.normalizeAngleDeg(atan2(toX, -toZ) * Math3D.RAD_TO_DEG)
            bot.yawDeg = Math3D.lerpAngleDeg(bot.yawDeg, lookYaw, (dt * 7.5f).coerceAtMost(1f))

            // Strafe while keeping combat spacing
            val rightX = Math3D.rightX(lookYaw) * bot.aiStrafeDir
            val rightZ = Math3D.rightZ(lookYaw) * bot.aiStrafeDir
            val push = when {
                bestEnemyDist > 26f -> 0.7f
                bestEnemyDist < 12f -> -0.55f
                else -> 0f
            }
            val moveDirX = rightX + Math3D.forwardX(lookYaw) * push
            val moveDirZ = rightZ + Math3D.forwardZ(lookYaw) * push
            bot.vx = Math3D.lerp(bot.vx, moveDirX * 5.2f, (dt * 8f).coerceAtMost(1f))
            bot.vz = Math3D.lerp(bot.vz, moveDirZ * 5.2f, (dt * 8f).coerceAtMost(1f))

            // Shoot periodically with realistic spread so fights feel fair and exciting
            bot.aiReactionTimer -= dt
            if (bot.fireCooldown <= 0f && bot.reloadTimer <= 0f && bot.healTimer <= 0f && bot.aiReactionTimer <= 0f) {
                val slot = bot.currentWeapon
                if (slot.inMag > 0) {
                    fireBotWeapon(bot, bestEnemy, bestEnemyDist)
                } else {
                    startReload(bot)
                }
            }
            integrateCombatantPhysics(bot, dt)
            return
        } else {
            // Patrol toward waypoints inside safe zone
            bot.aiRetargetTimer -= dt
            if (bot.aiRetargetTimer <= 0f || Math3D.distXZ(bot.x, bot.z, bot.aiTargetX, bot.aiTargetZ) < 6f) {
                val ang = rng.nextFloat() * Math.PI.toFloat() * 2f
                val rad = rng.nextFloat() * (nextZoneRadius * 0.85f).coerceAtLeast(10f)
                bot.aiTargetX = nextZoneX + cos(ang) * rad
                bot.aiTargetZ = nextZoneZ + sin(ang) * rad
                bot.aiRetargetTimer = 4f + rng.nextFloat() * 5f
            }
            desiredX = bot.aiTargetX
            desiredZ = bot.aiTargetZ
            bot.aiReactionTimer = 0.35f
        }

        val dx = desiredX - bot.x
        val dz = desiredZ - bot.z
        val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
        val dirX = dx / d
        val dirZ = dz / d
        bot.vx = Math3D.lerp(bot.vx, dirX * speed, (dt * 6f).coerceAtMost(1f))
        bot.vz = Math3D.lerp(bot.vz, dirZ * speed, (dt * 6f).coerceAtMost(1f))
        val targetYaw = Math3D.normalizeAngleDeg(atan2(dirX, -dirZ) * Math3D.RAD_TO_DEG)
        bot.yawDeg = Math3D.lerpAngleDeg(bot.yawDeg, targetYaw, (dt * 7f).coerceAtMost(1f))

        integrateCombatantPhysics(bot, dt)
    }

    private fun fireBotWeapon(bot: Combatant, target: Combatant, dist: Float) {
        val slot = bot.currentWeapon
        val w = slot.weapon
        slot.inMag--
        // Slightly slower cadence than player for fair mobile combat
        bot.fireCooldown = w.fireInterval * (if (target.isPlayer) 2.25f else 1.75f) + rng.nextFloat() * 0.14f
        bot.muzzleFlashTimer = 0.06f
        bot.recoilTimer = 0.12f
        bot.lastShotTime = matchTime

        val distToPlayer = Math3D.distXZ(bot.x, bot.z, player.x, player.z)
        if (distToPlayer < 95f) {
            soundEngine?.playWeaponShot(w, (1f - distToPlayer / 95f) * 0.65f)
        }

        val muzzleX = bot.x + Math3D.forwardX(bot.yawDeg) * 0.8f
        val muzzleY = bot.y + 1.45f
        val muzzleZ = bot.z + Math3D.forwardZ(bot.yawDeg) * 0.8f

        val missJitter = if (target.isPlayer) 2.2f else 1.8f
        val tx = target.x + (rng.nextFloat() - 0.5f) * missJitter * (dist / 24f).coerceIn(0.6f, 2.1f)
        val ty = target.y + 1.1f + (rng.nextFloat() - 0.5f) * 0.7f
        val tz = target.z + (rng.nextFloat() - 0.5f) * missJitter * (dist / 24f).coerceIn(0.6f, 2.1f)

        tracers.add(TracerFX(muzzleX, muzzleY, muzzleZ, tx, ty, tz, 1f, 0.42f, 0.25f, 0.075f, 0.075f))

        // Hit chance scales cleanly with distance
        val hitChance = (0.62f - dist * 0.006f).coerceIn(0.16f, 0.55f)
        if (rng.nextFloat() < hitChance) {
            val scaledDamage = w.damage * (if (target.isPlayer) 0.48f else 0.72f)
            applyDamage(target, bot, scaledDamage, w)
            spawnBurst(tx, ty, tz, 1f, 0.35f, 0.2f, 3, 3.2f)
        }
    }

    private fun integrateCombatantPhysics(c: Combatant, dt: Float) {
        c.vy -= 22f * dt
        c.x += c.vx * dt
        c.z += c.vz * dt
        c.y += c.vy * dt

        IslandWorld.resolveCollisions(c.x, c.z, 0.62f, tmpXZ)
        c.x = tmpXZ[0]; c.z = tmpXZ[1]

        val groundY = IslandWorld.terrainHeight(c.x, c.z).coerceAtLeast(IslandWorld.WATER_LEVEL - 0.2f)
        if (c.y <= groundY) {
            c.y = groundY
            c.vy = 0f
            c.grounded = true
        }

        c.moveSpeed = sqrt(c.vx * c.vx + c.vz * c.vz)
        if (c.moveSpeed > 0.3f && c.grounded) {
            c.walkPhase += c.moveSpeed * dt * 1.45f
        }
    }

    private fun updateCombatantCommon(c: Combatant, dt: Float) {
        if (c.fireCooldown > 0f) c.fireCooldown -= dt
        if (c.muzzleFlashTimer > 0f) c.muzzleFlashTimer -= dt
        if (c.recoilTimer > 0f) c.recoilTimer -= dt
        if (c.hurtFlashTimer > 0f) c.hurtFlashTimer -= dt

        if (c.reloadTimer > 0f) {
            c.reloadTimer -= dt
            if (c.reloadTimer <= 0f) {
                val slot = c.currentWeapon
                val needed = slot.weapon.magSize - slot.inMag
                val take = minOf(needed, slot.reserve)
                slot.inMag += take
                slot.reserve -= take
                if (c.isPlayer) showToast("${slot.weapon.shortName} RELOADED")
            }
        }

        if (c.healTimer > 0f) {
            c.healTimer -= dt
            if (c.healTimer <= 0f && c.medkits > 0) {
                c.medkits--
                c.health = (c.health + 55f).coerceAtMost(c.maxHealth)
                if (c.isPlayer) {
                    soundEngine?.playHeal()
                    showToast("+55 HEALTH")
                }
            }
        }

        // Safe zone storm damage
        val distFromZone = Math3D.distXZ(c.x, c.z, zoneX, zoneZ)
        if (distFromZone > zoneRadius) {
            val stormDps = (2.8f + zoneStage * 1.9f)
            applyDamage(c, null, stormDps * dt, null, isStorm = true)
        }
    }

    private fun updateVehicles(dt: Float) {
        for (v in vehicles) {
            if (v.driverId == player.id && player.alive) {
                val throttle = (if (gasInput) 1f else 0f) - (if (brakeInput) 1f else 0f) + moveInputY * 0.85f
                val clampedThrottle = throttle.coerceIn(-1f, 1f)
                val steer = (if (steerRightInput) 1f else 0f) - (if (steerLeftInput) 1f else 0f) + moveInputX * 0.9f
                val clampedSteer = steer.coerceIn(-1f, 1f)

                val maxFwd = 26f
                val maxRev = -10f
                v.speed += clampedThrottle * (if (clampedThrottle >= 0f) 18f else 22f) * dt
                if (abs(clampedThrottle) < 0.05f) {
                    v.speed = Math3D.lerp(v.speed, 0f, (dt * 2.8f).coerceAtMost(1f))
                }
                v.speed = v.speed.coerceIn(maxRev, maxFwd)

                if (abs(v.speed) > 0.6f) {
                    val dirSign = if (v.speed >= 0f) 1f else -1f
                    v.yawDeg = Math3D.normalizeAngleDeg(v.yawDeg + clampedSteer * 78f * dirSign * dt)
                    if (abs(clampedSteer) < 0.1f) {
                        camYawDeg = Math3D.lerpAngleDeg(camYawDeg, v.yawDeg, (dt * 2.5f).coerceAtMost(1f))
                    }
                }

                val fx = Math3D.forwardX(v.yawDeg)
                val fz = Math3D.forwardZ(v.yawDeg)
                val prevX = v.x; val prevZ = v.z
                v.x += fx * v.speed * dt
                v.z += fz * v.speed * dt

                IslandWorld.resolveCollisions(v.x, v.z, 1.9f, tmpXZ)
                if (abs(tmpXZ[0] - v.x) > 0.02f || abs(tmpXZ[1] - v.z) > 0.02f) {
                    v.speed *= 0.35f
                }
                v.x = tmpXZ[0]; v.z = tmpXZ[1]

                distanceTraveled += Math3D.distXZ(prevX, prevZ, v.x, v.z)
                v.y = IslandWorld.terrainHeight(v.x, v.z)
                val frontH = IslandWorld.terrainHeight(v.x + fx * 2f, v.z + fz * 2f)
                v.pitchDeg = atan2(frontH - v.y, 2f) * Math3D.RAD_TO_DEG
                v.wheelSpin += v.speed * dt * 2.4f

                // Sync driver position inside vehicle
                player.x = v.x; player.y = v.y; player.z = v.z; player.yawDeg = v.yawDeg

                // Dust puffs behind wheels
                if (abs(v.speed) > 7f && rng.nextFloat() < 0.35f) {
                    spawnBurst(v.x - fx * 2.1f, v.y + 0.3f, v.z - fz * 2.1f, 0.78f, 0.68f, 0.50f, 1, 1.4f)
                }

                // Roadkill check against enemy bots!
                if (abs(v.speed) > 9f) {
                    for (bot in combatants) {
                        if (!bot.alive || bot.isPlayer) continue
                        if (Math3D.distXZ(v.x, v.z, bot.x, bot.z) < 2.65f) {
                            val killed = applyDamage(bot, player, 95f, null, vehicleHit = true)
                            hitMarkerTimer = 0.25f
                            hitMarkerKill = killed
                            soundEngine?.playHit(killed)
                            spawnBurst(bot.x, bot.y + 1.1f, bot.z, 1f, 0.45f, 0.2f, 8, 5f)
                            v.speed *= 0.78f
                        }
                    }
                }
            } else {
                v.speed = Math3D.lerp(v.speed, 0f, (dt * 3f).coerceAtMost(1f))
                v.y = IslandWorld.terrainHeight(v.x, v.z)
            }
        }
    }

    private fun exitVehicle(c: Combatant) {
        val v = vehicles.getOrNull(c.vehicleIndex) ?: return
        v.driverId = -1
        c.vehicleIndex = -1
        val ex = v.x - Math3D.rightX(v.yawDeg) * 2.8f
        val ez = v.z - Math3D.rightZ(v.yawDeg) * 2.8f
        IslandWorld.resolveCollisions(ex, ez, 0.7f, tmpXZ)
        c.x = tmpXZ[0]; c.z = tmpXZ[1]
        c.y = IslandWorld.terrainHeight(c.x, c.z)
        c.vx = 0f; c.vz = 0f; c.vy = 0f
        soundEngine?.playUiClick()
    }

    private fun applyDamage(
        victim: Combatant,
        attacker: Combatant?,
        rawDamage: Float,
        weapon: WeaponType?,
        isStorm: Boolean = false,
        vehicleHit: Boolean = false
    ): Boolean {
        if (!victim.alive) return false
        var remaining = rawDamage
        if (!isStorm && victim.armor > 0f) {
            val absorbed = (remaining * 0.45f).coerceAtMost(victim.armor)
            victim.armor -= absorbed
            remaining -= absorbed
        }
        victim.health -= remaining
        victim.hurtFlashTimer = 0.22f

        if (attacker != null && !isStorm) {
            attacker.damageDealt += rawDamage.toInt()
        }

        if (victim.isPlayer && !isStorm) {
            damageFlashTimer = 0.35f
            if (attacker != null) {
                val dx = attacker.x - victim.x
                val dz = attacker.z - victim.z
                damageDirDeg = Math3D.normalizeAngleDeg(atan2(dx, -dz) * Math3D.RAD_TO_DEG - camYawDeg)
            }
            screenShake = (screenShake + 0.38f).coerceAtMost(1f)
            soundEngine?.playPlayerDamaged()
        }

        if (victim.health <= 0f) {
            victim.health = 0f
            victim.alive = false
            if (victim.vehicleIndex >= 0) {
                vehicles.getOrNull(victim.vehicleIndex)?.driverId = -1
                victim.vehicleIndex = -1
            }
            if (attacker != null) attacker.kills++
            val remainingAlive = combatants.count { it.alive }
            if (victim.isPlayer) {
                finalPlacement = remainingAlive + 1
            }
            // Drop loot crate from eliminated bot
            lootItems.add(
                WorldLoot(
                    nextLootId++,
                    if (rng.nextBoolean()) LootKind.MEDKIT else LootKind.AMMO,
                    victim.x, IslandWorld.terrainHeight(victim.x, victim.z), victim.z
                )
            )
            killFeed.add(
                0,
                KillFeedEntry(
                    id = nextKillFeedId++,
                    killer = if (isStorm) "SAFE ZONE" else (attacker?.name ?: "UNKNOWN"),
                    victim = victim.name,
                    weaponShort = when {
                        isStorm -> "STORM"
                        vehicleHit -> "SUV"
                        else -> weapon?.shortName ?: "HIT"
                    },
                    playerInvolved = victim.isPlayer || attacker?.isPlayer == true,
                    timeRemaining = 5.5f
                )
            )
            if (killFeed.size > 4) killFeed.removeAt(killFeed.lastIndex)
            return true
        }
        return false
    }

    private fun startReload(c: Combatant) {
        val slot = c.currentWeapon
        if (c.reloadTimer > 0f || slot.inMag >= slot.weapon.magSize || slot.reserve <= 0) return
        c.reloadTimer = slot.weapon.reloadTime
        c.healTimer = 0f
        if (c.isPlayer) soundEngine?.playReload()
    }

    private fun shouldAutoPickup(kind: LootKind): Boolean {
        return kind == LootKind.AMMO || kind == LootKind.MEDKIT || kind == LootKind.ARMOR
    }

    private fun pickupLoot(c: Combatant, loot: WorldLoot) {
        loot.collected = true
        when (loot.kind) {
            LootKind.AMMO -> {
                c.slots.forEach { it.reserve += it.weapon.magSize * 2 }
                if (c.isPlayer) showToast("+AMMO PACK")
            }
            LootKind.MEDKIT -> {
                c.medkits = (c.medkits + 1).coerceAtMost(5)
                if (c.isPlayer) showToast("+1 MEDKIT")
            }
            LootKind.ARMOR -> {
                c.armor = (c.armor + 45f).coerceAtMost(c.maxArmor)
                if (c.isPlayer) showToast("+KEVLAR ARMOR")
            }
            LootKind.WEAPON_AR -> equipLootWeapon(c, WeaponType.ASSAULT_RIFLE)
            LootKind.WEAPON_SMG -> equipLootWeapon(c, WeaponType.SMG)
            LootKind.WEAPON_SHOTGUN -> equipLootWeapon(c, WeaponType.SHOTGUN)
            LootKind.WEAPON_SNIPER -> equipLootWeapon(c, WeaponType.SNIPER)
        }
        if (c.isPlayer) soundEngine?.playPickup()
    }

    private fun equipLootWeapon(c: Combatant, w: WeaponType) {
        val existingIdx = c.slots.indexOfFirst { it.weapon == w }
        if (existingIdx >= 0) {
            c.slots[existingIdx].reserve += w.magSize * 2
            c.activeSlot = existingIdx
        } else {
            if (c.slots.size < 2) {
                c.slots.add(WeaponSlotState(w, w.magSize, w.magSize * 3))
                c.activeSlot = c.slots.lastIndex
            } else {
                c.slots[c.activeSlot] = WeaponSlotState(w, w.magSize, w.magSize * 3)
            }
        }
        c.reloadTimer = 0f
        if (c.isPlayer) showToast("EQUIPPED ${w.displayName}")
    }

    private fun updateSafeZone(dt: Float) {
        zoneTimer -= dt
        if (!zoneShrinking) {
            if (zoneTimer <= 0f) {
                zoneShrinking = true
                startZoneX = zoneX
                startZoneZ = zoneZ
                startZoneRadius = zoneRadius
                zonePhaseDuration = (20f - zoneStage * 1.5f).coerceAtLeast(10f)
                zoneTimer = zonePhaseDuration
                showToast("SAFE ZONE CLOSING!")
            }
        } else {
            val t = (1f - (zoneTimer / zonePhaseDuration)).coerceIn(0f, 1f)
            zoneX = Math3D.lerp(startZoneX, nextZoneX, t)
            zoneZ = Math3D.lerp(startZoneZ, nextZoneZ, t)
            zoneRadius = Math3D.lerp(startZoneRadius, nextZoneRadius, t)

            if (zoneTimer <= 0f) {
                zoneShrinking = false
                zoneStage++
                zonePhaseDuration = (16f - zoneStage * 1.5f).coerceAtLeast(8f)
                zoneTimer = zonePhaseDuration
                val shrinkFactor = 0.54f
                val targetR = (zoneRadius * shrinkFactor).coerceAtLeast(7f)
                val maxShift = (zoneRadius - targetR) * 0.55f
                val ang = rng.nextFloat() * Math.PI.toFloat() * 2f
                nextZoneX = (zoneX + cos(ang) * maxShift * rng.nextFloat()).coerceIn(-90f, 90f)
                nextZoneZ = (zoneZ + sin(ang) * maxShift * rng.nextFloat()).coerceIn(-90f, 90f)
                nextZoneRadius = targetR
            }
        }
    }

    private fun updateEffects(dt: Float) {
        if (hitMarkerTimer > 0f) hitMarkerTimer -= dt
        if (damageFlashTimer > 0f) damageFlashTimer -= dt
        if (pickupToastTimer > 0f) {
            pickupToastTimer -= dt
            if (pickupToastTimer <= 0f) pickupToast = null
        }

        val ti = tracers.iterator()
        while (ti.hasNext()) {
            val tr = ti.next()
            tr.life -= dt
            if (tr.life <= 0f) ti.remove()
        }

        val pi = particles.iterator()
        while (pi.hasNext()) {
            val p = pi.next()
            p.life -= dt
            if (p.life <= 0f) {
                pi.remove()
            } else {
                p.vy -= 9.5f * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt
            }
        }
    }

    private fun updateKillFeed(dt: Float) {
        for (i in killFeed.indices) {
            val e = killFeed[i]
            killFeed[i] = e.copy(timeRemaining = e.timeRemaining - dt)
        }
        killFeed.removeAll { it.timeRemaining <= 0f }
    }

    private fun checkMatchEnd() {
        val aliveCount = combatants.count { it.alive }
        if (!player.alive) {
            phase = MatchPhase.DEFEAT
            if (!matchEndNotified) {
                matchEndNotified = true
                soundEngine?.playMatchResult(false)
                onMatchEnded?.invoke(false, player.kills, player.damageDealt)
            }
        } else if (aliveCount <= 1) {
            phase = MatchPhase.VICTORY
            finalPlacement = 1
            if (!matchEndNotified) {
                matchEndNotified = true
                soundEngine?.playMatchResult(true)
                onMatchEnded?.invoke(true, player.kills, player.damageDealt)
            }
        }
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int, speed: Float) {
        val cap = settings.graphicsQuality.maxParticles
        for (i in 0 until count) {
            if (particles.size >= cap) break
            particles.add(
                ParticleFX(
                    x = x, y = y, z = z,
                    vx = (rng.nextFloat() - 0.5f) * speed * 2f,
                    vy = rng.nextFloat() * speed,
                    vz = (rng.nextFloat() - 0.5f) * speed * 2f,
                    r = r, g = g, b = b,
                    size = 0.22f + rng.nextFloat() * 0.25f,
                    life = 0.28f + rng.nextFloat() * 0.28f,
                    maxLife = 0.56f
                )
            )
        }
    }

    private fun findNearestVehicle(x: Float, z: Float, maxDist: Float): WorldVehicle? {
        var best: WorldVehicle? = null
        var bestD2 = maxDist * maxDist
        for (v in vehicles) {
            val d2 = Math3D.distSqXZ(x, z, v.x, v.z)
            if (d2 < bestD2) { bestD2 = d2; best = v }
        }
        return best
    }

    private fun findNearestLoot(x: Float, z: Float, maxDist: Float): WorldLoot? {
        var best: WorldLoot? = null
        var bestD2 = maxDist * maxDist
        for (l in lootItems) {
            if (l.collected) continue
            val d2 = Math3D.distSqXZ(x, z, l.x, l.z)
            if (d2 < bestD2) { bestD2 = d2; best = l }
        }
        return best
    }

    private fun showToast(msg: String) {
        pickupToast = msg
        pickupToastTimer = 1.9f
    }

    fun computeCameraPosition(): Vec3 {
        val inVehicle = player.vehicleIndex >= 0
        val dist = if (inVehicle) 11.5f else Math3D.lerp(6.8f, 3.2f, adsBlend)
        val rightShift = if (inVehicle) 0f else Math3D.lerp(1.05f, 0.78f, adsBlend)
        val targetH = if (inVehicle) 2.6f else Math3D.lerp(2.05f, 1.82f, adsBlend)

        val effectivePitch = (camPitchDeg - camRecoilPitch).coerceIn(-18f, 52f)
        val yawRad = camYawDeg * Math3D.DEG_TO_RAD
        val pitchRad = effectivePitch * Math3D.DEG_TO_RAD

        val backX = -sin(yawRad) * cos(pitchRad)
        val backY = sin(pitchRad)
        val backZ = cos(yawRad) * cos(pitchRad)

        val cx = player.x + backX * dist + Math3D.rightX(camYawDeg) * rightShift
        var cy = player.y + targetH + backY * dist
        val cz = player.z + backZ * dist + Math3D.rightZ(camYawDeg) * rightShift

        val minGround = IslandWorld.terrainHeight(cx, cz) + 0.9f
        if (cy < minGround) cy = minGround

        val shakeX = if (screenShake > 0.01f) (rng.nextFloat() - 0.5f) * screenShake * 0.25f else 0f
        val shakeY = if (screenShake > 0.01f) (rng.nextFloat() - 0.5f) * screenShake * 0.25f else 0f

        return Vec3(cx + shakeX, cy + shakeY, cz)
    }

    @Synchronized
    fun snapshotHud(): HudSnapshot {
        val aliveCount = combatants.count { it.alive }
        val activeSlotState = player.slots.getOrNull(player.activeSlot)
        val nearVeh = player.vehicleIndex < 0 && findNearestVehicle(player.x, player.z, 6.2f) != null
        val nearLoot = if (player.vehicleIndex < 0) findNearestLoot(player.x, player.z, 3.8f) else null
        val veh = if (player.vehicleIndex >= 0) vehicles.getOrNull(player.vehicleIndex) else null
        val outsideZone = Math3D.distXZ(player.x, player.z, zoneX, zoneZ) > zoneRadius

        val dots = ArrayList<MinimapDot>(32)
        for (l in lootItems) {
            if (!l.collected) dots.add(MinimapDot(l.x, l.z, 0))
        }
        for (v in vehicles) {
            dots.add(MinimapDot(v.x, v.z, 1))
        }
        for (c in combatants) {
            if (!c.isPlayer && c.alive && (matchTime - c.lastShotTime < 2.2f || Math3D.distXZ(c.x, c.z, player.x, player.z) < 28f)) {
                dots.add(MinimapDot(c.x, c.z, 2))
            }
        }

        val spread = if (activeSlotState != null) {
            Math3D.lerp(activeSlotState.weapon.spreadDeg * 4.5f, 4f, adsBlend) +
                player.moveSpeed * 0.65f +
                (if (player.recoilTimer > 0f) 9f else 0f)
        } else 10f

        return HudSnapshot(
            phase = phase,
            aliveCount = aliveCount,
            totalParticipants = combatants.size,
            kills = player.kills,
            damageDealt = player.damageDealt,
            placement = if (player.alive) aliveCount else finalPlacement,
            survivalSeconds = matchTime.toInt(),
            distanceMeters = distanceTraveled.toInt(),
            health = player.health,
            maxHealth = player.maxHealth,
            armor = player.armor,
            maxArmor = player.maxArmor,
            medkits = player.medkits,
            isHealing = player.healTimer > 0f,
            healProgress = if (player.healTimer > 0f) (1f - player.healTimer / 2.6f).coerceIn(0f, 1f) else 0f,
            isReloading = player.reloadTimer > 0f,
            reloadProgress = if (player.reloadTimer > 0f && activeSlotState != null) {
                (1f - player.reloadTimer / activeSlotState.weapon.reloadTime).coerceIn(0f, 1f)
            } else 0f,
            isAds = adsInput && player.vehicleIndex < 0,
            isSprinting = player.moveSpeed > 9.4f,
            inVehicle = player.vehicleIndex >= 0,
            vehicleSpeedKmh = abs(((veh?.speed ?: 0f) * 3.4f).toInt()),
            vehicleHp = veh?.health ?: 100f,
            nearVehicle = nearVeh,
            nearLootLabel = nearLoot?.kind?.label,
            slots = player.slots.map { HudWeaponSlot(it.weapon, it.inMag, it.reserve) },
            activeSlot = player.activeSlot,
            playerX = player.x,
            playerZ = player.z,
            playerYawDeg = camYawDeg,
            zoneX = zoneX,
            zoneZ = zoneZ,
            zoneRadius = zoneRadius,
            nextZoneX = nextZoneX,
            nextZoneZ = nextZoneZ,
            nextZoneRadius = nextZoneRadius,
            zoneShrinking = zoneShrinking,
            zoneTimerSec = zoneTimer.toInt().coerceAtLeast(0),
            zoneStage = zoneStage,
            outsideZone = outsideZone,
            crosshairSpread = spread,
            hitMarkerAlpha = (hitMarkerTimer / 0.22f).coerceIn(0f, 1f),
            hitMarkerKill = hitMarkerKill,
            damageFlashAlpha = (damageFlashTimer / 0.35f).coerceIn(0f, 1f),
            damageDirDeg = damageDirDeg,
            pickupToast = pickupToast,
            fps = fpsEstimate,
            killFeed = killFeed.toList(),
            minimapDots = dots
        )
    }
}
