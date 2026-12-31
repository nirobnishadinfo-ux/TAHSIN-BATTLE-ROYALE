package com.example.engine

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    fun copyFrom(other: Vec3) {
        x = other.x; y = other.y; z = other.z
    }

    fun set(nx: Float, ny: Float, nz: Float) {
        x = nx; y = ny; z = nz
    }

    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun lengthXZ(): Float = sqrt(x * x + z * z)
}

object Math3D {
    const val DEG_TO_RAD = (Math.PI / 180.0).toFloat()
    const val RAD_TO_DEG = (180.0 / Math.PI).toFloat()

    fun clamp(v: Float, min: Float, max: Float): Float = if (v < min) min else if (v > max) max else v

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun lerpAngleDeg(a: Float, b: Float, t: Float): Float {
        var diff = (b - a) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return a + diff * t
    }

    fun normalizeAngleDeg(a: Float): Float {
        var r = a % 360f
        if (r < 0f) r += 360f
        return r
    }

    fun forwardX(yawDeg: Float): Float = sin(yawDeg * DEG_TO_RAD)
    fun forwardZ(yawDeg: Float): Float = -cos(yawDeg * DEG_TO_RAD)

    fun rightX(yawDeg: Float): Float = cos(yawDeg * DEG_TO_RAD)
    fun rightZ(yawDeg: Float): Float = sin(yawDeg * DEG_TO_RAD)

    fun distSqXZ(ax: Float, az: Float, bx: Float, bz: Float): Float {
        val dx = bx - ax
        val dz = bz - az
        return dx * dx + dz * dz
    }

    fun distXZ(ax: Float, az: Float, bx: Float, bz: Float): Float = sqrt(distSqXZ(ax, az, bx, bz))

    /**
     * Slab method ray-AABB intersection. Returns hit distance t >= 0 or -1f on miss.
     */
    fun rayIntersectAABB(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float,
        maxDist: Float
    ): Float {
        var tmin = 0f
        var tmax = maxDist

        if (abs(dx) < 1e-6f) {
            if (ox < minX || ox > maxX) return -1f
        } else {
            val invD = 1f / dx
            var t1 = (minX - ox) * invD
            var t2 = (maxX - ox) * invD
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            if (t1 > tmin) tmin = t1
            if (t2 < tmax) tmax = t2
            if (tmin > tmax) return -1f
        }

        if (abs(dy) < 1e-6f) {
            if (oy < minY || oy > maxY) return -1f
        } else {
            val invD = 1f / dy
            var t1 = (minY - oy) * invD
            var t2 = (maxY - oy) * invD
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            if (t1 > tmin) tmin = t1
            if (t2 < tmax) tmax = t2
            if (tmin > tmax) return -1f
        }

        if (abs(dz) < 1e-6f) {
            if (oz < minZ || oz > maxZ) return -1f
        } else {
            val invD = 1f / dz
            var t1 = (minZ - oz) * invD
            var t2 = (maxZ - oz) * invD
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            if (t1 > tmin) tmin = t1
            if (t2 < tmax) tmax = t2
            if (tmin > tmax) return -1f
        }

        return tmin
    }

    /**
     * Ray-vertical cylinder intersection for crisp soldier hitboxes.
     * Returns hit distance t >= 0 or -1f on miss.
     */
    fun rayIntersectCylinder(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        cx: Float, cz: Float,
        radius: Float, minY: Float, maxY: Float,
        maxDist: Float
    ): Float {
        val rx = ox - cx
        val rz = oz - cz
        val a = dx * dx + dz * dz
        if (a < 1e-6f) return -1f
        val b = 2f * (rx * dx + rz * dz)
        val c = rx * rx + rz * rz - radius * radius
        val disc = b * b - 4f * a * c
        if (disc < 0f) return -1f
        val sqrtD = sqrt(disc)
        var t = (-b - sqrtD) / (2f * a)
        if (t < 0f) t = (-b + sqrtD) / (2f * a)
        if (t < 0f || t > maxDist) return -1f
        val hitY = oy + dy * t
        return if (hitY in minY..maxY) t else -1f
    }

    /**
     * Push circle (x, z, r) cleanly out of axis-aligned box [minX..maxX, minZ..maxZ].
     */
    fun resolveCircleAABB(
        x: Float, z: Float, radius: Float,
        minX: Float, minZ: Float, maxX: Float, maxZ: Float,
        outXZ: FloatArray
    ): Boolean {
        val closestX = clamp(x, minX, maxX)
        val closestZ = clamp(z, minZ, maxZ)
        val dx = x - closestX
        val dz = z - closestZ
        val d2 = dx * dx + dz * dz
        if (d2 >= radius * radius) return false
        if (d2 < 1e-6f) {
            // Inside box: push along shallowest axis
            val penLeft = x - minX
            val penRight = maxX - x
            val penTop = z - minZ
            val penBottom = maxZ - z
            val minPen = minOf(penLeft, penRight, penTop, penBottom)
            when (minPen) {
                penLeft -> { outXZ[0] = minX - radius; outXZ[1] = z }
                penRight -> { outXZ[0] = maxX + radius; outXZ[1] = z }
                penTop -> { outXZ[0] = x; outXZ[1] = minZ - radius }
                else -> { outXZ[0] = x; outXZ[1] = maxZ + radius }
            }
        } else {
            val d = sqrt(d2)
            val overlap = radius - d
            outXZ[0] = x + (dx / d) * overlap
            outXZ[1] = z + (dz / d) * overlap
        }
        return true
    }
}
