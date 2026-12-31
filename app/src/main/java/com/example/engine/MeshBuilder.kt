package com.example.engine

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Packed interleaved vertex buffer: [px, py, pz, nx, ny, nz, r, g, b] (9 floats / vertex).
 */
class GlMesh(val buffer: FloatBuffer, val vertexCount: Int) {
    companion object {
        const val STRIDE_FLOATS = 9
        const val STRIDE_BYTES = STRIDE_FLOATS * 4
    }
}

class MeshBuilder(initialFloats: Int = 65536) {
    private var data = FloatArray(initialFloats)
    private var size = 0

    private fun ensure(extra: Int) {
        if (size + extra > data.size) {
            val newCap = maxOf(data.size * 2, size + extra + 4096)
            data = data.copyOf(newCap)
        }
    }

    fun vertex(
        px: Float, py: Float, pz: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float
    ) {
        ensure(9)
        data[size++] = px; data[size++] = py; data[size++] = pz
        data[size++] = nx; data[size++] = ny; data[size++] = nz
        data[size++] = r; data[size++] = g; data[size++] = b
    }

    fun tri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-6f)
        nx /= len; ny /= len; nz /= len
        vertex(x1, y1, z1, nx, ny, nz, r, g, b)
        vertex(x2, y2, z2, nx, ny, nz, r, g, b)
        vertex(x3, y3, z3, nx, ny, nz, r, g, b)
    }

    fun quad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        r: Float, g: Float, b: Float
    ) {
        tri(x1, y1, z1, x2, y2, z2, x3, y3, z3, r, g, b)
        tri(x1, y1, z1, x3, y3, z3, x4, y4, z4, r, g, b)
    }

    fun box(
        cx: Float, cy: Float, cz: Float,
        w: Float, h: Float, d: Float,
        r: Float, g: Float, b: Float,
        topBrighten: Float = 1.08f
    ) {
        val hw = w * 0.5f; val hh = h * 0.5f; val hd = d * 0.5f
        val x0 = cx - hw; val x1 = cx + hw
        val y0 = cy - hh; val y1 = cy + hh
        val z0 = cz - hd; val z1 = cz + hd
        val tr = (r * topBrighten).coerceAtMost(1f)
        val tg = (g * topBrighten).coerceAtMost(1f)
        val tb = (b * topBrighten).coerceAtMost(1f)
        // Front (+Z)
        quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b)
        // Back (-Z)
        quad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r * 0.92f, g * 0.92f, b * 0.92f)
        // Left (-X)
        quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r * 0.95f, g * 0.95f, b * 0.95f)
        // Right (+X)
        quad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r * 0.97f, g * 0.97f, b * 0.97f)
        // Top (+Y)
        quad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, tr, tg, tb)
        // Bottom (-Y)
        quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r * 0.6f, g * 0.6f, b * 0.6f)
    }

    fun cone(
        cx: Float, baseY: Float, cz: Float,
        radius: Float, height: Float, segments: Int,
        r: Float, g: Float, b: Float
    ) {
        val topY = baseY + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * Math.PI.toFloat() * 2f
            val a1 = ((i + 1).toFloat() / segments) * Math.PI.toFloat() * 2f
            val x0 = cx + cos(a0) * radius; val z0 = cz + sin(a0) * radius
            val x1 = cx + cos(a1) * radius; val z1 = cz + sin(a1) * radius
            tri(x0, baseY, z0, cx, topY, cz, x1, baseY, z1, r, g, b)
        }
    }

    fun cylinder(
        cx: Float, baseY: Float, cz: Float,
        rBottom: Float, rTop: Float, height: Float, segments: Int,
        r: Float, g: Float, b: Float,
        openEnds: Boolean = false
    ) {
        val topY = baseY + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * Math.PI.toFloat() * 2f
            val a1 = ((i + 1).toFloat() / segments) * Math.PI.toFloat() * 2f
            val ca0 = cos(a0); val sa0 = sin(a0)
            val ca1 = cos(a1); val sa1 = sin(a1)
            val bx0 = cx + ca0 * rBottom; val bz0 = cz + sa0 * rBottom
            val bx1 = cx + ca1 * rBottom; val bz1 = cz + sa1 * rBottom
            val tx0 = cx + ca0 * rTop; val tz0 = cz + sa0 * rTop
            val tx1 = cx + ca1 * rTop; val tz1 = cz + sa1 * rTop
            quad(bx0, baseY, bz0, tx0, topY, tz0, tx1, topY, tz1, bx1, baseY, bz1, r, g, b)
            if (!openEnds) {
                tri(cx, topY, cz, tx1, topY, tz1, tx0, topY, tz0, r * 1.06f, g * 1.06f, b * 1.06f)
            }
        }
    }

    fun build(): GlMesh {
        val bb = ByteBuffer.allocateDirect(size * 4).order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        fb.put(data, 0, size)
        fb.position(0)
        return GlMesh(fb, size / GlMesh.STRIDE_FLOATS)
    }
}

object WorldMeshFactory {

    fun buildTerrainMesh(gridSteps: Int = 88): GlMesh {
        val mb = MeshBuilder(gridSteps * gridSteps * 6 * 9)
        val half = IslandWorld.HALF_SIZE
        val step = (half * 2f) / gridSteps
        val rgb = FloatArray(3)
        val normal = FloatArray(3)

        fun terrainNormal(x: Float, z: Float) {
            val eps = 2.0f
            val hL = IslandWorld.terrainHeight(x - eps, z)
            val hR = IslandWorld.terrainHeight(x + eps, z)
            val hD = IslandWorld.terrainHeight(x, z - eps)
            val hU = IslandWorld.terrainHeight(x, z + eps)
            var nx = hL - hR
            var ny = 2f * eps
            var nz = hD - hU
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            normal[0] = nx / len; normal[1] = ny / len; normal[2] = nz / len
        }

        fun terrainColor(x: Float, z: Float, y: Float, ny: Float) {
            val rDist = sqrt(x * x + z * z)
            val onRoad = IslandWorld.isOnRoad(x, z, IslandWorld.ROAD_HALF_WIDTH)
            val centerStripe = rDist < 108f && (
                (abs(x) < 0.42f && abs(z) < 108f && ((z.toInt() and 6) < 3)) ||
                (abs(z) < 0.42f && abs(x) < 108f && ((x.toInt() and 6) < 3))
            )

            when {
                y < -0.6f -> { // Submerged seabed
                    rgb[0] = 0.24f; rgb[1] = 0.34f; rgb[2] = 0.32f
                }
                centerStripe -> { // Yellow highway line
                    rgb[0] = 0.90f; rgb[1] = 0.72f; rgb[2] = 0.20f
                }
                onRoad && y > 0.3f -> { // Asphalt road
                    val n = 0.03f * sin(x * 0.4f + z * 0.35f)
                    rgb[0] = 0.26f + n; rgb[1] = 0.27f + n; rgb[2] = 0.29f + n
                }
                y < 1.15f -> { // Golden beach sand
                    val blend = ((y - 0.1f) / 1.05f).coerceIn(0f, 1f)
                    rgb[0] = Math3D.lerp(0.84f, 0.76f, blend)
                    rgb[1] = Math3D.lerp(0.75f, 0.68f, blend)
                    rgb[2] = Math3D.lerp(0.50f, 0.44f, blend)
                }
                ny < 0.87f -> { // Steep cliff rock
                    rgb[0] = 0.46f; rgb[1] = 0.43f; rgb[2] = 0.39f
                }
                y > 7.4f -> { // Sunlit highland scrub
                    rgb[0] = 0.42f; rgb[1] = 0.49f; rgb[2] = 0.29f
                }
                else -> { // Lush tropical grass with organic variation
                    val patch = 0.5f + 0.5f * sin(x * 0.07f) * cos(z * 0.07f)
                    rgb[0] = Math3D.lerp(0.24f, 0.34f, patch)
                    rgb[1] = Math3D.lerp(0.46f, 0.55f, patch)
                    rgb[2] = Math3D.lerp(0.20f, 0.26f, patch)
                }
            }
        }

        for (gz in 0 until gridSteps) {
            val z0 = -half + gz * step
            val z1 = z0 + step
            for (gx in 0 until gridSteps) {
                val x0 = -half + gx * step
                val x1 = x0 + step

                val y00 = IslandWorld.terrainHeight(x0, z0)
                val y10 = IslandWorld.terrainHeight(x1, z0)
                val y01 = IslandWorld.terrainHeight(x0, z1)
                val y11 = IslandWorld.terrainHeight(x1, z1)

                val cx = (x0 + x1) * 0.5f
                val cz = (z0 + z1) * 0.5f
                val cy = (y00 + y10 + y01 + y11) * 0.25f

                terrainNormal(cx, cz)
                val ny = normal[1]
                terrainColor(cx, cz, cy, ny)
                val cr = rgb[0]; val cg = rgb[1]; val cb = rgb[2]

                terrainNormal(x0, z0); mb.vertex(x0, y00, z0, normal[0], normal[1], normal[2], cr, cg, cb)
                terrainNormal(x0, z1); mb.vertex(x0, y01, z1, normal[0], normal[1], normal[2], cr, cg, cb)
                terrainNormal(x1, z1); mb.vertex(x1, y11, z1, normal[0], normal[1], normal[2], cr, cg, cb)

                terrainNormal(x0, z0); mb.vertex(x0, y00, z0, normal[0], normal[1], normal[2], cr, cg, cb)
                terrainNormal(x1, z1); mb.vertex(x1, y11, z1, normal[0], normal[1], normal[2], cr, cg, cb)
                terrainNormal(x1, z0); mb.vertex(x1, y10, z0, normal[0], normal[1], normal[2], cr, cg, cb)
            }
        }
        return mb.build()
    }

    fun buildPropsAndBuildingsMesh(): GlMesh {
        val mb = MeshBuilder(120000)

        for (b in IslandWorld.buildings) {
            val wr = b.wallColor[0]; val wg = b.wallColor[1]; val wb = b.wallColor[2]
            val rr = b.roofColor[0]; val rg = b.roofColor[1]; val rb = b.roofColor[2]
            val yBase = b.baseY - 1.2f
            val totalH = b.height + 1.2f

            when (b.style) {
                BuildingStyle.WAREHOUSE -> {
                    mb.box(b.x, yBase + totalH * 0.5f, b.z, b.width, totalH, b.depth, wr, wg, wb)
                    // Overhanging sloped roof
                    mb.box(b.x, b.baseY + b.height + 0.35f, b.z, b.width + 1.2f, 0.7f, b.depth + 1.2f, rr, rg, rb)
                    mb.box(b.x, b.baseY + b.height + 0.9f, b.z, b.width * 0.72f, 0.65f, b.depth * 0.72f, rr * 0.9f, rg * 0.9f, rb * 0.9f)
                    // Recessed dark windows + door trim
                    mb.box(b.x, b.baseY + 2.2f, b.z + b.depth * 0.5f + 0.06f, 2.8f, 3.4f, 0.14f, 0.12f, 0.15f, 0.18f)
                    mb.box(b.x - b.width * 0.28f, b.baseY + 3.2f, b.z + b.depth * 0.5f + 0.06f, 2.0f, 1.3f, 0.14f, 0.14f, 0.22f, 0.30f)
                    mb.box(b.x + b.width * 0.28f, b.baseY + 3.2f, b.z + b.depth * 0.5f + 0.06f, 2.0f, 1.3f, 0.14f, 0.14f, 0.22f, 0.30f)
                    mb.box(b.x - b.width * 0.28f, b.baseY + 3.2f, b.z - b.depth * 0.5f - 0.06f, 2.0f, 1.3f, 0.14f, 0.14f, 0.22f, 0.30f)
                    mb.box(b.x + b.width * 0.28f, b.baseY + 3.2f, b.z - b.depth * 0.5f - 0.06f, 2.0f, 1.3f, 0.14f, 0.14f, 0.22f, 0.30f)
                }
                BuildingStyle.VILLA -> {
                    mb.box(b.x, yBase + totalH * 0.5f, b.z, b.width, totalH, b.depth, wr, wg, wb)
                    // Terracotta/slate roof cornice + pyramid peak
                    mb.box(b.x, b.baseY + b.height + 0.3f, b.z, b.width + 1.1f, 0.6f, b.depth + 1.1f, rr, rg, rb)
                    mb.cone(b.x, b.baseY + b.height + 0.6f, b.z, maxOf(b.width, b.depth) * 0.62f, 2.2f, 4, rr * 1.05f, rg * 1.05f, rb * 1.05f)
                    // Warm lit dark windows
                    mb.box(b.x, b.baseY + 2.8f, b.z + b.depth * 0.5f + 0.06f, b.width * 0.55f, 1.4f, 0.14f, 0.16f, 0.20f, 0.26f)
                    mb.box(b.x, b.baseY + 2.8f, b.z - b.depth * 0.5f - 0.06f, b.width * 0.55f, 1.4f, 0.14f, 0.16f, 0.20f, 0.26f)
                    mb.box(b.x + b.width * 0.5f + 0.06f, b.baseY + 1.6f, b.z, 0.14f, 3.0f, 2.1f, 0.26f, 0.18f, 0.12f)
                }
                BuildingStyle.BUNKER -> {
                    mb.box(b.x, yBase + totalH * 0.5f, b.z, b.width, totalH, b.depth, wr, wg, wb)
                    mb.box(b.x, b.baseY + b.height + 0.45f, b.z, b.width + 0.8f, 0.9f, b.depth + 0.8f, rr, rg, rb)
                    // Firing slit
                    mb.box(b.x, b.baseY + 3.0f, b.z + b.depth * 0.5f + 0.06f, b.width * 0.7f, 0.6f, 0.18f, 0.08f, 0.10f, 0.12f)
                    mb.box(b.x, b.baseY + 3.0f, b.z - b.depth * 0.5f - 0.06f, b.width * 0.7f, 0.6f, 0.18f, 0.08f, 0.10f, 0.12f)
                }
                BuildingStyle.TOWER -> {
                    // 4 heavy tactical stilts + elevated lookout deck + roof
                    val legOffX = b.width * 0.36f
                    val legOffZ = b.depth * 0.36f
                    val legH = b.height * 0.72f
                    for (sx in listOf(-1f, 1f)) {
                        for (sz in listOf(-1f, 1f)) {
                            mb.box(b.x + sx * legOffX, b.baseY + legH * 0.5f - 0.6f, b.z + sz * legOffZ, 0.65f, legH + 1.2f, 0.65f, wr, wg, wb)
                        }
                    }
                    mb.box(b.x, b.baseY + legH, b.z, b.width, 0.7f, b.depth, wr * 0.9f, wg * 0.9f, wb * 0.9f)
                    mb.box(b.x, b.baseY + legH + 0.95f, b.z, b.width, 1.3f, b.depth, rr * 0.85f, rg * 0.85f, rb * 0.85f)
                    mb.box(b.x, b.baseY + b.height, b.z, b.width + 1.0f, 0.45f, b.depth + 1.0f, rr, rg, rb)
                }
                BuildingStyle.CRATE_CLUSTER -> {
                    mb.box(b.x - 0.8f, b.baseY + 0.85f, b.z, 1.7f, 1.7f, 1.7f, wr, wg, wb)
                    mb.box(b.x + 0.85f, b.baseY + 0.75f, b.z + 0.2f, 1.5f, 1.5f, 1.5f, wr * 0.88f, wg * 0.88f, wb * 0.88f)
                    mb.box(b.x - 0.2f, b.baseY + 2.0f, b.z - 0.1f, 1.2f, 1.0f, 1.2f, 0.30f, 0.44f, 0.28f)
                }
                BuildingStyle.SANDBAG -> {
                    mb.box(b.x, b.baseY + 0.65f, b.z, b.width, 1.3f, b.depth, wr, wg, wb)
                    mb.box(b.x, b.baseY + 1.35f, b.z, b.width * 0.92f, 0.35f, b.depth * 0.85f, wr * 1.06f, wg * 1.06f, wb * 1.06f)
                }
            }
        }

        // Pine and Palm Trees
        for (tr in IslandWorld.trees) {
            val s = tr.scale
            val baseY = tr.y - 0.5f
            if (tr.isPalm) {
                mb.cylinder(tr.x, baseY, tr.z, 0.42f * s, 0.24f * s, 6.2f * s, 6, 0.46f, 0.34f, 0.20f)
                val crownY = baseY + 6.0f * s
                for (i in 0 until 6) {
                    val ang = (i * 60f + tr.rotDeg) * Math3D.DEG_TO_RAD
                    val fx = tr.x + cos(ang) * 2.2f * s
                    val fz = tr.z + sin(ang) * 2.2f * s
                    mb.tri(
                        tr.x, crownY + 0.25f * s, tr.z,
                        fx - sin(ang) * 0.6f * s, crownY - 0.55f * s, fz + cos(ang) * 0.6f * s,
                        fx + sin(ang) * 0.6f * s, crownY - 0.55f * s, fz - cos(ang) * 0.6f * s,
                        0.18f, 0.54f, 0.22f
                    )
                }
            } else {
                mb.cylinder(tr.x, baseY, tr.z, 0.46f * s, 0.28f * s, 2.8f * s, 6, 0.38f, 0.26f, 0.16f)
                mb.cone(tr.x, baseY + 2.1f * s, tr.z, 2.4f * s, 3.4f * s, 6, 0.12f, 0.38f, 0.18f)
                mb.cone(tr.x, baseY + 4.1f * s, tr.z, 1.9f * s, 3.0f * s, 6, 0.15f, 0.45f, 0.21f)
                mb.cone(tr.x, baseY + 5.8f * s, tr.z, 1.25f * s, 2.3f * s, 6, 0.20f, 0.52f, 0.24f)
            }
        }

        // Boulders
        for (rk in IslandWorld.rocks) {
            mb.cylinder(rk.x, rk.y - 0.6f, rk.z, rk.radius * 1.1f, rk.radius * 0.68f, rk.height + 0.5f, 6, 0.48f, 0.46f, 0.43f)
        }

        return mb.build()
    }

    fun buildOceanMesh(): GlMesh {
        val mb = MeshBuilder(16 * 16 * 6 * 9)
        val half = 420f
        val steps = 18
        val step = (half * 2f) / steps
        for (gz in 0 until steps) {
            val z0 = -half + gz * step
            val z1 = z0 + step
            for (gx in 0 until steps) {
                val x0 = -half + gx * step
                val x1 = x0 + step
                mb.quad(
                    x0, IslandWorld.WATER_LEVEL, z1,
                    x1, IslandWorld.WATER_LEVEL, z1,
                    x1, IslandWorld.WATER_LEVEL, z0,
                    x0, IslandWorld.WATER_LEVEL, z0,
                    0.06f, 0.46f, 0.58f
                )
            }
        }
        return mb.build()
    }

    fun buildUnitBoxMesh(): GlMesh {
        val mb = MeshBuilder(12 * 3 * 9)
        mb.box(0f, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f, topBrighten = 1.06f)
        return mb.build()
    }

    fun buildSafeZoneCylinder(segments: Int = 64): GlMesh {
        val mb = MeshBuilder(segments * 6 * 9)
        mb.cylinder(0f, -8f, 0f, 1f, 1f, 70f, segments, 0f, 0.9f, 1f, openEnds = true)
        return mb.build()
    }

    fun buildSkyDomeMesh(): GlMesh {
        val mb = MeshBuilder(32 * 8 * 6 * 9)
        val radius = 390f
        val rings = 8
        val slices = 28
        for (r in 0 until rings) {
            val lat0 = (r.toFloat() / rings) * (Math.PI.toFloat() * 0.52f) - 0.08f
            val lat1 = ((r + 1).toFloat() / rings) * (Math.PI.toFloat() * 0.52f) - 0.08f
            val t0 = (r.toFloat() / rings).coerceIn(0f, 1f)
            val t1 = ((r + 1).toFloat() / rings).coerceIn(0f, 1f)
            // Golden hour horizon -> warm coral -> deep cerulean twilight zenith
            val c0r = Math3D.lerp(0.98f, 0.16f, t0 * 0.9f)
            val c0g = Math3D.lerp(0.64f, 0.34f, t0)
            val c0b = Math3D.lerp(0.34f, 0.62f, t0)
            val c1r = Math3D.lerp(0.98f, 0.16f, t1 * 0.9f)
            val c1g = Math3D.lerp(0.64f, 0.34f, t1)
            val c1b = Math3D.lerp(0.34f, 0.62f, t1)

            for (s in 0 until slices) {
                val lon0 = (s.toFloat() / slices) * Math.PI.toFloat() * 2f
                val lon1 = ((s + 1).toFloat() / slices) * Math.PI.toFloat() * 2f
                val x00 = cos(lat0) * cos(lon0) * radius
                val y00 = sin(lat0) * radius
                val z00 = cos(lat0) * sin(lon0) * radius
                val x10 = cos(lat0) * cos(lon1) * radius
                val y10 = sin(lat0) * radius
                val z10 = cos(lat0) * sin(lon1) * radius
                val x01 = cos(lat1) * cos(lon0) * radius
                val y01 = sin(lat1) * radius
                val z01 = cos(lat1) * sin(lon0) * radius
                val x11 = cos(lat1) * cos(lon1) * radius
                val y11 = sin(lat1) * radius
                val z11 = cos(lat1) * sin(lon1) * radius

                mb.vertex(x00, y00, z00, 0f, 1f, 0f, c0r, c0g, c0b)
                mb.vertex(x01, y01, z01, 0f, 1f, 0f, c1r, c1g, c1b)
                mb.vertex(x11, y11, z11, 0f, 1f, 0f, c1r, c1g, c1b)

                mb.vertex(x00, y00, z00, 0f, 1f, 0f, c0r, c0g, c0b)
                mb.vertex(x11, y11, z11, 0f, 1f, 0f, c1r, c1g, c1b)
                mb.vertex(x10, y10, z10, 0f, 1f, 0f, c0r, c0g, c0b)
            }
        }
        return mb.build()
    }
}
