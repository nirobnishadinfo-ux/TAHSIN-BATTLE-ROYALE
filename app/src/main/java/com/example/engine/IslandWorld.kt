package com.example.engine

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class BuildingStyle {
    WAREHOUSE,
    VILLA,
    BUNKER,
    TOWER,
    CRATE_CLUSTER,
    SANDBAG
}

data class WorldBuilding(
    val x: Float,
    val z: Float,
    val baseY: Float,
    val width: Float,
    val depth: Float,
    val height: Float,
    val style: BuildingStyle,
    val wallColor: FloatArray,
    val roofColor: FloatArray
) {
    val minX: Float get() = x - width * 0.5f
    val maxX: Float get() = x + width * 0.5f
    val minZ: Float get() = z - depth * 0.5f
    val maxZ: Float get() = z + depth * 0.5f
    val minY: Float get() = baseY - 1.5f
    val maxY: Float get() = baseY + height
}

data class WorldTree(
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float,
    val isPalm: Boolean,
    val rotDeg: Float
)

data class WorldRock(
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val height: Float,
    val rotDeg: Float
)

data class VehicleSpawn(
    val x: Float,
    val z: Float,
    val yawDeg: Float,
    val bodyColor: FloatArray
)

/**
 * Deterministic procedural 3D tropical battle royale island map.
 * Shared identically by the 3D renderer, physics simulation, AI navigation, and minimap.
 */
object IslandWorld {
    const val HALF_SIZE = 180f
    const val PLAYABLE_RADIUS = 148f
    const val WATER_LEVEL = 0.0f
    const val ROAD_HALF_WIDTH = 4.6f
    const val RING_ROAD_RADIUS = 56f

    val buildings: List<WorldBuilding>
    val trees: List<WorldTree>
    val rocks: List<WorldRock>
    val vehicleSpawns: List<VehicleSpawn>
    val lootSpawnPoints: List<Pair<Float, Float>>

    init {
        val bList = mutableListOf<WorldBuilding>()
        fun addB(
            x: Float, z: Float, w: Float, d: Float, h: Float,
            style: BuildingStyle,
            wall: FloatArray, roof: FloatArray
        ) {
            val y = terrainHeight(x, z)
            bList.add(WorldBuilding(x, z, y, w, d, h, style, wall, roof))
        }

        val concrete = floatArrayOf(0.76f, 0.75f, 0.71f, 1f)
        val plasterWarm = floatArrayOf(0.86f, 0.79f, 0.68f, 1f)
        val militaryOlive = floatArrayOf(0.41f, 0.45f, 0.36f, 1f)
        val steelDark = floatArrayOf(0.28f, 0.32f, 0.36f, 1f)
        val roofRust = floatArrayOf(0.62f, 0.27f, 0.20f, 1f)
        val roofSlate = floatArrayOf(0.26f, 0.33f, 0.40f, 1f)
        val roofAmber = floatArrayOf(0.74f, 0.50f, 0.20f, 1f)
        val crateWood = floatArrayOf(0.58f, 0.41f, 0.24f, 1f)
        val sandbagCol = floatArrayOf(0.70f, 0.62f, 0.46f, 1f)

        // CENTRAL PLAZA (around 0,0)
        addB(-16f, -16f, 11f, 8f, 5.2f, BuildingStyle.WAREHOUSE, concrete, roofSlate)
        addB(18f, -14f, 9f, 9f, 6.0f, BuildingStyle.VILLA, plasterWarm, roofRust)
        addB(-18f, 17f, 10f, 9f, 5.5f, BuildingStyle.VILLA, plasterWarm, roofAmber)
        addB(16f, 18f, 5.5f, 5.5f, 9.5f, BuildingStyle.TOWER, steelDark, roofRust)
        addB(0f, -10f, 3.6f, 2.2f, 1.8f, BuildingStyle.CRATE_CLUSTER, crateWood, crateWood)
        addB(-8f, 6f, 4.4f, 1.3f, 1.4f, BuildingStyle.SANDBAG, sandbagCol, sandbagCol)
        addB(8f, -4f, 1.4f, 4.2f, 1.4f, BuildingStyle.SANDBAG, sandbagCol, sandbagCol)

        // ALPHA BASE (North: z ~ -82)
        addB(-24f, -84f, 14f, 8.5f, 5.4f, BuildingStyle.WAREHOUSE, militaryOlive, roofSlate)
        addB(20f, -86f, 12f, 8f, 4.6f, BuildingStyle.BUNKER, concrete, steelDark)
        addB(0f, -100f, 5.2f, 5.2f, 10.2f, BuildingStyle.TOWER, militaryOlive, steelDark)
        addB(-10f, -72f, 3.2f, 2.4f, 1.9f, BuildingStyle.CRATE_CLUSTER, crateWood, crateWood)

        // HARBOR TOWN (South: z ~ +82)
        addB(-26f, 78f, 10f, 9f, 5.6f, BuildingStyle.VILLA, plasterWarm, roofRust)
        addB(24f, 82f, 11f, 8.5f, 5.0f, BuildingStyle.WAREHOUSE, concrete, roofAmber)
        addB(8f, 98f, 9f, 8f, 5.4f, BuildingStyle.VILLA, plasterWarm, roofSlate)
        addB(-8f, 70f, 4.0f, 1.3f, 1.4f, BuildingStyle.SANDBAG, sandbagCol, sandbagCol)

        // RIDGE OUTPOST (West: x ~ -88)
        addB(-88f, -18f, 10f, 10f, 5.0f, BuildingStyle.BUNKER, concrete, roofSlate)
        addB(-84f, 20f, 12f, 8f, 5.4f, BuildingStyle.WAREHOUSE, militaryOlive, roofAmber)
        addB(-102f, 0f, 5.0f, 5.0f, 9.8f, BuildingStyle.TOWER, steelDark, roofRust)

        // SUNSET VILLAGE (East: x ~ +88)
        addB(86f, -16f, 10f, 8.5f, 5.6f, BuildingStyle.VILLA, plasterWarm, roofRust)
        addB(88f, 18f, 11f, 9f, 5.2f, BuildingStyle.VILLA, concrete, roofAmber)
        addB(72f, 0f, 3.4f, 2.4f, 1.9f, BuildingStyle.CRATE_CLUSTER, crateWood, crateWood)

        // Mid-field tactical cover crates & sandbags
        addB(42f, 42f, 3.2f, 2.2f, 1.8f, BuildingStyle.CRATE_CLUSTER, crateWood, crateWood)
        addB(-44f, 40f, 3.2f, 2.2f, 1.8f, BuildingStyle.CRATE_CLUSTER, crateWood, crateWood)
        addB(42f, -42f, 3.2f, 2.2f, 1.8f, BuildingStyle.CRATE_CLUSTER, crateWood, crateWood)
        addB(-44f, -42f, 3.2f, 2.2f, 1.8f, BuildingStyle.CRATE_CLUSTER, crateWood, crateWood)

        buildings = bList

        // Deterministic trees (guaranteed clear of roads and buildings)
        val rng = Random(202607)
        val tList = mutableListOf<WorldTree>()
        var attempts = 0
        while (tList.size < 78 && attempts < 1400) {
            attempts++
            val angle = rng.nextFloat() * Math.PI.toFloat() * 2f
            val rad = 22f + sqrt(rng.nextFloat()) * 116f
            val tx = cos(angle) * rad
            val tz = sin(angle) * rad
            val ty = terrainHeight(tx, tz)
            if (ty < 0.7f || isOnRoad(tx, tz, 6.2f) || isInsideAnyBuilding(tx, tz, 4.6f)) continue
            if (tList.any { Math3D.distSqXZ(tx, tz, it.x, it.z) < 48f }) continue
            val isPalm = ty < 3.6f || rad > 96f
            tList.add(
                WorldTree(
                    x = tx, y = ty, z = tz,
                    scale = 0.85f + rng.nextFloat() * 0.55f,
                    isPalm = isPalm,
                    rotDeg = rng.nextFloat() * 360f
                )
            )
        }
        trees = tList

        // Deterministic boulders
        val rList = mutableListOf<WorldRock>()
        attempts = 0
        while (rList.size < 34 && attempts < 900) {
            attempts++
            val angle = rng.nextFloat() * Math.PI.toFloat() * 2f
            val rad = 26f + sqrt(rng.nextFloat()) * 112f
            val rx = cos(angle) * rad
            val rz = sin(angle) * rad
            val ry = terrainHeight(rx, rz)
            if (ry < 0.35f || isOnRoad(rx, rz, 6.4f) || isInsideAnyBuilding(rx, rz, 5.2f)) continue
            if (rList.any { Math3D.distSqXZ(rx, rz, it.x, it.z) < 85f }) continue
            if (tList.any { Math3D.distSqXZ(rx, rz, it.x, it.z) < 20f }) continue
            val radius = 1.6f + rng.nextFloat() * 1.9f
            rList.add(
                WorldRock(
                    x = rx, y = ry, z = rz,
                    radius = radius,
                    height = radius * (0.9f + rng.nextFloat() * 0.45f),
                    rotDeg = rng.nextFloat() * 360f
                )
            )
        }
        rocks = rList

        // Drivable armored SUVs along roads & compounds
        vehicleSpawns = listOf(
            VehicleSpawn(0f, 34f, 0f, floatArrayOf(0.86f, 0.58f, 0.14f, 1f)),     // Tactical Amber SUV near Central
            VehicleSpawn(56f, 2f, 180f, floatArrayOf(0.32f, 0.42f, 0.30f, 1f)),   // Olive Military Jeep East
            VehicleSpawn(-56f, -6f, 0f, floatArrayOf(0.72f, 0.64f, 0.48f, 1f)),   // Desert Tan Buggy West
            VehicleSpawn(2f, -56f, 90f, floatArrayOf(0.24f, 0.38f, 0.52f, 1f))    // Tactical Navy SUV North
        )

        // Curated high-value loot locations across compounds and ring road
        lootSpawnPoints = listOf(
            // Central Plaza
            0f to 0f, -8f to -14f, 11f to -14f, -10f to 15f, 10f to 15f,
            4f to -18f, -4f to 18f, 22f to 2f, -22f to -2f,
            // Alpha Base
            -14f to -82f, 10f to -84f, 0f to -90f, -28f to -74f, 26f to -74f,
            // Harbor Town
            -16f to 78f, 14f to 80f, 0f to 92f, -12f to 96f, 20f to 96f,
            // Ridge Outpost
            -78f to -16f, -74f to 18f, -92f to 2f, -66f to 0f,
            // Sunset Village
            76f to -14f, 78f to 16f, 66f to 4f, 96f to 0f,
            // Ring road caches
            40f to 36f, -40f to 38f, 38f to -38f, -40f to -38f,
            0f to 52f, 0f to -52f, 52f to 0f, -52f to 0f,
            // Outer ridges
            64f to 68f, -64f to 68f, 64f to -68f, -64f to -68f
        )
    }

    /**
     * Smooth analytical heightmap with coastal beaches, rolling tactical hills,
     * gentle central plateau, and submerged seabed outside the island radius.
     */
    fun terrainHeight(x: Float, z: Float): Float {
        val r = sqrt(x * x + z * z)
        // Organic island coastline modulation
        val angle = kotlin.math.atan2(z, x)
        val coastMod = 12f * sin(angle * 3f + 0.5f) + 7f * cos(angle * 5f - 0.8f)
        val islandEdge = PLAYABLE_RADIUS + coastMod

        val normR = r / islandEdge
        if (normR >= 1.25f) return -5.5f

        // Base dome plateau dropping cleanly into beach and ocean
        val baseMask = Math3D.clamp(1f - normR * normR * normR, -1f, 1f)
        var h = baseMask * 5.2f

        // Rolling hills
        val hills = 2.6f * sin(x * 0.032f + 0.4f) * cos(z * 0.030f - 0.2f) +
            1.4f * sin((x + z) * 0.048f) +
            0.9f * cos((x - z) * 0.065f)

        // Two scenic ridge hills in NW and SE quadrants
        val nwPeak = 6.2f * exp(-((x + 88f) * (x + 88f) + (z + 62f) * (z + 62f)) / 2400f)
        val sePeak = 5.4f * exp(-((x - 86f) * (x - 86f) + (z - 64f) * (z - 64f)) / 2200f)
        val nePeak = 4.5f * exp(-((x - 74f) * (x - 74f) + (z + 78f) * (z + 78f)) / 1800f)

        h += (hills * 0.85f + nwPeak + sePeak + nePeak) * Math3D.clamp(1.1f - normR, 0f, 1f)

        // Flatten central plaza slightly so combat around main buildings feels crisp
        val centralFlat = exp(-(x * x + z * z) / 1450f)
        h = Math3D.lerp(h, 3.6f, centralFlat * 0.72f)

        // Subtle sink along beach lip
        if (normR > 0.84f) {
            val drop = (normR - 0.84f) / 0.28f
            h -= drop * drop * 6.4f
        }
        return h
    }

    fun isOnRoad(x: Float, z: Float, halfWidth: Float = ROAD_HALF_WIDTH): Boolean {
        val r = sqrt(x * x + z * z)
        if (r > 116f) return false
        val onNS = abs(x) < halfWidth && abs(z) < 110f
        val onEW = abs(z) < halfWidth && abs(x) < 110f
        val onRing = abs(r - RING_ROAD_RADIUS) < halfWidth * 0.92f
        return onNS || onEW || onRing
    }

    fun isInsideAnyBuilding(x: Float, z: Float, padding: Float = 0f): Boolean {
        for (b in buildings) {
            if (x > b.minX - padding && x < b.maxX + padding &&
                z > b.minZ - padding && z < b.maxZ + padding
            ) return true
        }
        return false
    }

    /**
     * Resolves horizontal circle collision against buildings, rocks, tree trunks, and coastline.
     */
    fun resolveCollisions(x: Float, z: Float, radius: Float, outXZ: FloatArray) {
        var cx = x
        var cz = z
        val tmp = FloatArray(2)

        for (b in buildings) {
            if (Math3D.resolveCircleAABB(cx, cz, radius, b.minX, b.minZ, b.maxX, b.maxZ, tmp)) {
                cx = tmp[0]; cz = tmp[1]
            }
        }
        for (rk in rocks) {
            val dx = cx - rk.x
            val dz = cz - rk.z
            val minDist = radius + rk.radius * 0.82f
            val d2 = dx * dx + dz * dz
            if (d2 < minDist * minDist) {
                val d = sqrt(d2).coerceAtLeast(0.001f)
                cx = rk.x + (dx / d) * minDist
                cz = rk.z + (dz / d) * minDist
            }
        }
        for (tr in trees) {
            val dx = cx - tr.x
            val dz = cz - tr.z
            val minDist = radius + 0.58f * tr.scale
            val d2 = dx * dx + dz * dz
            if (d2 < minDist * minDist) {
                val d = sqrt(d2).coerceAtLeast(0.001f)
                cx = tr.x + (dx / d) * minDist
                cz = tr.z + (dz / d) * minDist
            }
        }

        // Clamp within playable island shoreline
        val dist = sqrt(cx * cx + cz * cz)
        val maxR = PLAYABLE_RADIUS - 10f
        if (dist > maxR) {
            cx = (cx / dist) * maxR
            cz = (cz / dist) * maxR
        }

        outXZ[0] = cx
        outXZ[1] = cz
    }

    /**
     * Returns closest solid world obstacle hit distance along ray, or maxDist if clear.
     */
    fun raycastEnvironment(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float
    ): Float {
        var best = maxDist
        for (b in buildings) {
            val t = Math3D.rayIntersectAABB(
                ox, oy, oz, dx, dy, dz,
                b.minX, b.minY, b.minZ,
                b.maxX, b.maxY, b.maxZ,
                best
            )
            if (t >= 0f && t < best) best = t
        }
        for (rk in rocks) {
            val t = Math3D.rayIntersectCylinder(
                ox, oy, oz, dx, dy, dz,
                rk.x, rk.z, rk.radius * 0.85f, rk.y - 0.5f, rk.y + rk.height * 0.9f,
                best
            )
            if (t >= 0f && t < best) best = t
        }
        // Coarse terrain step march for hill blocking
        val step = 4.5f
        var s = 4f
        while (s < best) {
            val px = ox + dx * s
            val py = oy + dy * s
            val pz = oz + dz * s
            if (py < terrainHeight(px, pz)) {
                best = s
                break
            }
            s += step
        }
        return best
    }

    fun hasLineOfSight(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float
    ): Boolean {
        val vx = bx - ax
        val vy = by - ay
        val vz = bz - az
        val dist = sqrt(vx * vx + vy * vy + vz * vz)
        if (dist < 0.5f) return true
        val hit = raycastEnvironment(ax, ay, az, vx / dist, vy / dist, vz / dist, dist - 0.4f)
        return hit >= dist - 0.5f
    }
}
