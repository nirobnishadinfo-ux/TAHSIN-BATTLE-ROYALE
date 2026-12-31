package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.LootKind
import com.example.data.WeaponType
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Hardware-accelerated OpenGL ES 2.0 renderer for TAHSIN BATTLE ROYALE.
 * Renders golden-hour lit terrain, buildings, animated soldiers, drivable SUVs,
 * glowing loot pickups, animated ocean waves, shrinking energy barrier, tracers & particles.
 */
class TahsinGLRenderer(
    private val sim: GameSimulation,
    private val onHudTick: () -> Unit
) : GLSurfaceView.Renderer {

    private var litProgram = 0
    private var fxProgram = 0

    // Lit shader handles
    private var uMvpLit = 0
    private var uModelLit = 0
    private var uTintLit = 0
    private var uFogColorLit = 0
    private var uFogRangeLit = 0
    private var uCamPosLit = 0
    private var uSunDirLit = 0
    private var aPosLit = 0
    private var aNormLit = 0
    private var aColLit = 0

    // FX shader handles
    private var uMvpFx = 0
    private var uColorFx = 0
    private var uTimeFx = 0
    private var uModeFx = 0
    private var aPosFx = 0
    private var aColFx = 0

    // Meshes
    private lateinit var terrainMesh: GlMesh
    private lateinit var propsMesh: GlMesh
    private lateinit var oceanMesh: GlMesh
    private lateinit var boxMesh: GlMesh
    private lateinit var zoneMesh: GlMesh
    private lateinit var skyMesh: GlMesh

    // Reusable matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tmpMatrix = FloatArray(16)

    private var lastFrameNs = 0L
    private var hudAccum = 0f
    private var fpsAccum = 0f
    private var fpsFrames = 0
    private var elapsed = 0f
    private var viewWidth = 1280
    private var viewHeight = 720

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.92f, 0.62f, 0.36f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        litProgram = buildProgram(LIT_VERT, LIT_FRAG)
        uMvpLit = GLES20.glGetUniformLocation(litProgram, "uMvp")
        uModelLit = GLES20.glGetUniformLocation(litProgram, "uModel")
        uTintLit = GLES20.glGetUniformLocation(litProgram, "uTint")
        uFogColorLit = GLES20.glGetUniformLocation(litProgram, "uFogColor")
        uFogRangeLit = GLES20.glGetUniformLocation(litProgram, "uFogRange")
        uCamPosLit = GLES20.glGetUniformLocation(litProgram, "uCamPos")
        uSunDirLit = GLES20.glGetUniformLocation(litProgram, "uSunDir")
        aPosLit = GLES20.glGetAttribLocation(litProgram, "aPos")
        aNormLit = GLES20.glGetAttribLocation(litProgram, "aNorm")
        aColLit = GLES20.glGetAttribLocation(litProgram, "aCol")

        fxProgram = buildProgram(FX_VERT, FX_FRAG)
        uMvpFx = GLES20.glGetUniformLocation(fxProgram, "uMvp")
        uColorFx = GLES20.glGetUniformLocation(fxProgram, "uColor")
        uTimeFx = GLES20.glGetUniformLocation(fxProgram, "uTime")
        uModeFx = GLES20.glGetUniformLocation(fxProgram, "uMode")
        aPosFx = GLES20.glGetAttribLocation(fxProgram, "aPos")
        aColFx = GLES20.glGetAttribLocation(fxProgram, "aCol")

        terrainMesh = WorldMeshFactory.buildTerrainMesh(86)
        propsMesh = WorldMeshFactory.buildPropsAndBuildingsMesh()
        oceanMesh = WorldMeshFactory.buildOceanMesh()
        boxMesh = WorldMeshFactory.buildUnitBoxMesh()
        zoneMesh = WorldMeshFactory.buildSafeZoneCylinder(64)
        skyMesh = WorldMeshFactory.buildSkyDomeMesh()

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        elapsed += dt

        fpsFrames++
        fpsAccum += dt
        if (fpsAccum >= 0.5f) {
            sim.fpsEstimate = (fpsFrames / fpsAccum).toInt().coerceIn(1, 120)
            fpsFrames = 0
            fpsAccum = 0f
        }

        sim.step(dt)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val aspect = viewWidth.toFloat() / viewHeight.toFloat()
        val fov = if (sim.player.vehicleIndex >= 0) 64f else Math3D.lerp(60f, 38f, sim.adsBlend)
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.35f, 480f)

        val camPos = sim.computeCameraPosition()
        val lookDist = 30f
        val effectivePitch = (sim.camPitchDeg - sim.camRecoilPitch).coerceIn(-18f, 52f)
        val yawRad = sim.camYawDeg * Math3D.DEG_TO_RAD
        val pitchRad = effectivePitch * Math3D.DEG_TO_RAD
        val lookX = camPos.x + sin(yawRad) * cos(pitchRad) * lookDist
        val lookY = camPos.y - sin(pitchRad) * lookDist
        val lookZ = camPos.z - cos(yawRad) * cos(pitchRad) * lookDist

        Matrix.setLookAtM(viewMatrix, 0, camPos.x, camPos.y, camPos.z, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 1. Sky dome (no depth write)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(fxProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camPos.x, -12f, camPos.z)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpFx, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(uColorFx, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(uTimeFx, elapsed)
        GLES20.glUniform1i(uModeFx, 0)
        drawFxMesh(skyMesh)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        // 2. Golden-hour lit terrain & world props
        val drawDist = sim.settings.graphicsQuality.drawDistance
        GLES20.glUseProgram(litProgram)
        GLES20.glUniform3f(uFogColorLit, 0.90f, 0.65f, 0.44f)
        GLES20.glUniform2f(uFogRangeLit, drawDist * 0.36f, drawDist)
        GLES20.glUniform3f(uCamPosLit, camPos.x, camPos.y, camPos.z)
        GLES20.glUniform3f(uSunDirLit, -0.58f, 0.64f, -0.50f)

        Matrix.setIdentityM(modelMatrix, 0)
        drawLitMesh(terrainMesh, 1f, 1f, 1f)
        drawLitMesh(propsMesh, 1f, 1f, 1f)

        // 3. Drivable armored SUVs
        for (v in sim.vehicles) {
            drawVehicle(v)
        }

        // 4. Articulated 3D Combatants (player + enemy AI bots)
        for (c in sim.combatants) {
            if (!c.alive || c.vehicleIndex >= 0) continue
            drawCombatant(c)
        }

        // 5. Floating Loot Pickups
        for (l in sim.lootItems) {
            if (l.collected) continue
            if (Math3D.distSqXZ(l.x, l.z, camPos.x, camPos.z) > 150f * 150f) continue
            drawLoot(l)
        }

        // 6. Animated Ocean Waves (translucent blend)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glUseProgram(fxProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpFx, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(uColorFx, 0.14f, 0.62f, 0.72f, 0.78f)
        GLES20.glUniform1f(uTimeFx, elapsed)
        GLES20.glUniform1i(uModeFx, 2) // ocean ripple shimmer
        drawFxMesh(oceanMesh)

        // 7. Bullet Tracers
        GLES20.glUniform1i(uModeFx, 0)
        for (tr in sim.tracers) {
            val alpha = (tr.life / tr.maxLife).coerceIn(0f, 1f)
            val dx = tr.x2 - tr.x1
            val dy = tr.y2 - tr.y1
            val dz = tr.z2 - tr.z1
            val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.05f)
            val midX = (tr.x1 + tr.x2) * 0.5f
            val midY = (tr.y1 + tr.y2) * 0.5f
            val midZ = (tr.z1 + tr.z2) * 0.5f
            val yaw = kotlin.math.atan2(dx, dz) * Math3D.RAD_TO_DEG
            val pitch = -kotlin.math.asin((dy / len).coerceIn(-1f, 1f)) * Math3D.RAD_TO_DEG
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, midX, midY, midZ)
            Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, pitch, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.09f, 0.09f, len.coerceAtMost(48f))
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(uMvpFx, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(uColorFx, tr.r, tr.g, tr.b, alpha * 0.9f)
            drawFxMesh(boxMesh)
        }

        // 8. Combat Particles (sparks, dust, impacts)
        for (p in sim.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            val sc = p.size * (0.5f + alpha * 0.8f)
            Matrix.scaleM(modelMatrix, 0, sc, sc, sc)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(uMvpFx, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(uColorFx, p.r, p.g, p.b, alpha)
            drawFxMesh(boxMesh)
        }

        // 9. Safe Zone Translucent Glowing Energy Barrier
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, sim.zoneX, 0f, sim.zoneZ)
        Matrix.scaleM(modelMatrix, 0, sim.zoneRadius, 1f, sim.zoneRadius)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpFx, 1, false, mvpMatrix, 0)
        if (sim.zoneShrinking) {
            GLES20.glUniform4f(uColorFx, 0.1f, 0.88f, 1.0f, 0.28f)
        } else {
            GLES20.glUniform4f(uColorFx, 0.0f, 0.78f, 0.96f, 0.20f)
        }
        GLES20.glUniform1i(uModeFx, 1) // animated scanline barrier
        drawFxMesh(zoneMesh)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)

        hudAccum += dt
        if (hudAccum >= 0.05f) {
            hudAccum = 0f
            onHudTick()
        }
    }

    private fun drawCombatant(c: Combatant) {
        val swing = if (c.moveSpeed > 0.35f) sin(c.walkPhase) * 32f else 0f
        val hurtTint = if (c.hurtFlashTimer > 0f) 1.5f else 1f
        val r = (c.shirtColor[0] * hurtTint).coerceAtMost(1f)
        val g = c.shirtColor[1] * (if (c.hurtFlashTimer > 0f) 0.45f else 1f)
        val b = c.shirtColor[2] * (if (c.hurtFlashTimer > 0f) 0.45f else 1f)

        // Base actor transform
        Matrix.setIdentityM(tmpMatrix, 0)
        Matrix.translateM(tmpMatrix, 0, c.x, c.y, c.z)
        Matrix.rotateM(tmpMatrix, 0, -c.yawDeg, 0f, 1f, 0f)

        // Legs
        drawBoxLocal(tmpMatrix, -0.18f, 0.44f, 0f, 0.24f, 0.84f, 0.24f, swing, 0.17f, 0.19f, 0.22f)
        drawBoxLocal(tmpMatrix, 0.18f, 0.44f, 0f, 0.24f, 0.84f, 0.24f, -swing, 0.17f, 0.19f, 0.22f)
        // Torso + tactical vest
        drawBoxLocal(tmpMatrix, 0f, 1.18f, 0f, 0.62f, 0.72f, 0.34f, 0f, r, g, b)
        drawBoxLocal(tmpMatrix, 0f, 1.22f, 0.01f, 0.66f, 0.50f, 0.38f, 0f, 0.14f, 0.16f, 0.19f)
        // Backpack
        drawBoxLocal(tmpMatrix, 0f, 1.20f, 0.26f, 0.44f, 0.52f, 0.20f, 0f, 0.24f, 0.26f, 0.22f)
        // Head + tactical helmet & visor
        drawBoxLocal(tmpMatrix, 0f, 1.76f, 0f, 0.38f, 0.38f, 0.38f, 0f, 0.84f, 0.66f, 0.52f)
        drawBoxLocal(tmpMatrix, 0f, 1.88f, 0f, 0.44f, 0.24f, 0.44f, 0f, 0.16f, 0.19f, 0.22f)
        val visorR = if (c.isPlayer) 1f else 1f
        val visorG = if (c.isPlayer) 0.72f else 0.24f
        val visorB = if (c.isPlayer) 0.12f else 0.18f
        drawBoxLocal(tmpMatrix, 0f, 1.77f, -0.20f, 0.34f, 0.12f, 0.08f, 0f, visorR, visorG, visorB)

        // Arms
        drawBoxLocal(tmpMatrix, -0.40f, 1.20f, -0.04f, 0.19f, 0.64f, 0.19f, -swing * 0.5f, r * 0.9f, g * 0.9f, b * 0.9f)
        drawBoxLocal(tmpMatrix, 0.40f, 1.22f, -0.18f, 0.19f, 0.58f, 0.19f, 65f, r * 0.9f, g * 0.9f, b * 0.9f)

        // Weapon silhouette held in right hand
        val w = c.currentWeapon.weapon
        val wLen = when (w) {
            WeaponType.SNIPER -> 1.45f
            WeaponType.ASSAULT_RIFLE -> 1.05f
            WeaponType.SHOTGUN -> 0.95f
            WeaponType.SMG -> 0.68f
            WeaponType.PISTOL -> 0.42f
        }
        val recoilZ = if (c.recoilTimer > 0f) 0.12f else 0f
        drawBoxLocal(tmpMatrix, 0.36f, 1.28f, -0.52f + recoilZ, 0.11f, 0.14f, wLen, 0f, 0.14f, 0.15f, 0.17f)

        // Muzzle flash flare
        if (c.muzzleFlashTimer > 0f) {
            GLES20.glUseProgram(fxProgram)
            drawFxBoxLocal(tmpMatrix, 0.36f, 1.30f, -0.56f - wLen * 0.55f, 0.34f, 0.34f, 0.42f, 1f, 0.85f, 0.28f, 0.95f)
            GLES20.glUseProgram(litProgram)
        }
    }

    private fun drawVehicle(v: WorldVehicle) {
        Matrix.setIdentityM(tmpMatrix, 0)
        Matrix.translateM(tmpMatrix, 0, v.x, v.y + 0.15f, v.z)
        Matrix.rotateM(tmpMatrix, 0, -v.yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(tmpMatrix, 0, v.pitchDeg, 1f, 0f, 0f)

        val r = v.bodyColor[0]; val g = v.bodyColor[1]; val b = v.bodyColor[2]
        // Lower armored chassis
        drawBoxLocal(tmpMatrix, 0f, 0.95f, 0f, 2.35f, 0.95f, 4.6f, 0f, r, g, b)
        // Upper cabin
        drawBoxLocal(tmpMatrix, 0f, 1.78f, 0.32f, 2.1f, 0.88f, 2.75f, 0f, r * 0.9f, g * 0.9f, b * 0.9f)
        // Windshield + rear glass
        drawBoxLocal(tmpMatrix, 0f, 1.78f, -1.07f, 1.92f, 0.62f, 0.08f, 0f, 0.12f, 0.22f, 0.30f)
        drawBoxLocal(tmpMatrix, 0f, 1.78f, 1.72f, 1.85f, 0.58f, 0.08f, 0f, 0.12f, 0.22f, 0.30f)
        // Roof rack + spare wheel
        drawBoxLocal(tmpMatrix, 0f, 2.28f, 0.32f, 1.65f, 0.16f, 2.1f, 0f, 0.16f, 0.17f, 0.19f)
        drawBoxLocal(tmpMatrix, 0f, 1.15f, 2.36f, 0.78f, 0.78f, 0.28f, 0f, 0.12f, 0.12f, 0.13f)
        // Headlights
        drawBoxLocal(tmpMatrix, -0.78f, 1.02f, -2.32f, 0.42f, 0.22f, 0.08f, 0f, 1f, 0.95f, 0.72f)
        drawBoxLocal(tmpMatrix, 0.78f, 1.02f, -2.32f, 0.42f, 0.22f, 0.08f, 0f, 1f, 0.95f, 0.72f)
        // 4 sturdy wheels
        val wRot = v.wheelSpin * Math3D.RAD_TO_DEG
        for (sx in listOf(-1.18f, 1.18f)) {
            for (sz in listOf(-1.42f, 1.42f)) {
                drawBoxLocal(tmpMatrix, sx, 0.50f, sz, 0.46f, 0.88f, 0.88f, wRot, 0.11f, 0.11f, 0.12f)
            }
        }
    }

    private fun drawLoot(l: WorldLoot) {
        val bob = sin(elapsed * 3.2f + l.id) * 0.18f
        val spin = (elapsed * 65f + l.id * 37f) % 360f
        Matrix.setIdentityM(tmpMatrix, 0)
        Matrix.translateM(tmpMatrix, 0, l.x, l.y + 0.75f + bob, l.z)
        Matrix.rotateM(tmpMatrix, 0, spin, 0f, 1f, 0f)

        val (r, g, b) = when (l.kind) {
            LootKind.MEDKIT -> Triple(0.20f, 0.92f, 0.48f)
            LootKind.ARMOR -> Triple(0.22f, 0.72f, 1.0f)
            LootKind.AMMO -> Triple(0.95f, 0.82f, 0.25f)
            LootKind.WEAPON_SNIPER -> Triple(0.76f, 0.34f, 0.95f)
            LootKind.WEAPON_SHOTGUN -> Triple(1.0f, 0.44f, 0.22f)
            LootKind.WEAPON_SMG -> Triple(0.18f, 0.86f, 0.92f)
            LootKind.WEAPON_AR -> Triple(1.0f, 0.72f, 0.10f)
        }
        drawBoxLocal(tmpMatrix, 0f, 0f, 0f, 0.72f, 0.48f, 0.72f, 0f, r, g, b)
        // Subtle glowing beacon column base
        GLES20.glUseProgram(fxProgram)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        drawFxBoxLocal(tmpMatrix, 0f, 0.2f, 0f, 1.05f, 0.08f, 1.05f, r, g, b, 0.45f)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glUseProgram(litProgram)
    }

    private fun drawBoxLocal(
        parent: FloatArray,
        ox: Float, oy: Float, oz: Float,
        sx: Float, sy: Float, sz: Float,
        rotXDeg: Float,
        r: Float, g: Float, b: Float
    ) {
        System.arraycopy(parent, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, ox, oy, oz)
        if (rotXDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotXDeg, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawLitMesh(boxMesh, r, g, b)
    }

    private fun drawFxBoxLocal(
        parent: FloatArray,
        ox: Float, oy: Float, oz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float, a: Float
    ) {
        System.arraycopy(parent, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, ox, oy, oz)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpFx, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(uColorFx, r, g, b, a)
        GLES20.glUniform1i(uModeFx, 0)
        drawFxMesh(boxMesh)
    }

    private fun drawLitMesh(mesh: GlMesh, tr: Float, tg: Float, tb: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpLit, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelLit, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(uTintLit, tr, tg, tb)

        val fb = mesh.buffer
        fb.position(0)
        GLES20.glEnableVertexAttribArray(aPosLit)
        GLES20.glVertexAttribPointer(aPosLit, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, fb)
        fb.position(3)
        GLES20.glEnableVertexAttribArray(aNormLit)
        GLES20.glVertexAttribPointer(aNormLit, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, fb)
        fb.position(6)
        GLES20.glEnableVertexAttribArray(aColLit)
        GLES20.glVertexAttribPointer(aColLit, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, fb)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun drawFxMesh(mesh: GlMesh) {
        val fb = mesh.buffer
        fb.position(0)
        GLES20.glEnableVertexAttribArray(aPosFx)
        GLES20.glVertexAttribPointer(aPosFx, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, fb)
        fb.position(6)
        GLES20.glEnableVertexAttribArray(aColFx)
        GLES20.glVertexAttribPointer(aColFx, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, fb)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun buildProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val sh = GLES20.glCreateShader(type)
        GLES20.glShaderSource(sh, src)
        GLES20.glCompileShader(sh)
        return sh
    }

    private companion object {
        const val LIT_VERT = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNorm;
            attribute vec3 aCol;
            varying vec3 vWorldPos;
            varying vec3 vNorm;
            varying vec3 vCol;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vNorm = normalize(mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz) * aNorm);
                vCol = aCol;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        const val LIT_FRAG = """
            precision mediump float;
            uniform vec3 uTint;
            uniform vec3 uFogColor;
            uniform vec2 uFogRange;
            uniform vec3 uCamPos;
            uniform vec3 uSunDir;
            varying vec3 vWorldPos;
            varying vec3 vNorm;
            varying vec3 vCol;
            void main() {
                vec3 n = normalize(vNorm);
                vec3 sun = normalize(uSunDir);
                float diff = max(dot(n, sun), 0.0);
                float hemi = n.y * 0.5 + 0.5;
                vec3 ambient = mix(vec3(0.24, 0.28, 0.34), vec3(0.58, 0.52, 0.44), hemi);
                vec3 sunLight = vec3(1.05, 0.88, 0.64) * diff;
                vec3 color = vCol * uTint * (ambient * 0.72 + sunLight * 0.88);
                float dist = length(vWorldPos - uCamPos);
                float fog = clamp((dist - uFogRange.x) / (uFogRange.y - uFogRange.x), 0.0, 1.0);
                color = mix(color, uFogColor, fog * fog);
                gl_FragColor = vec4(color, 1.0);
            }
        """

        const val FX_VERT = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            attribute vec3 aCol;
            varying vec3 vCol;
            varying vec3 vLocal;
            void main() {
                vCol = aCol;
                vLocal = aPos;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        const val FX_FRAG = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uTime;
            uniform int uMode;
            varying vec3 vCol;
            varying vec3 vLocal;
            void main() {
                if (uMode == 1) {
                    // Animated glowing safe zone energy wall
                    float scan = 0.55 + 0.45 * sin(vLocal.y * 0.55 - uTime * 3.5);
                    float edge = smoothstep(42.0, -4.0, vLocal.y);
                    gl_FragColor = vec4(uColor.rgb * (0.85 + 0.4 * scan), uColor.a * (0.45 + 0.55 * scan) * edge);
                } else if (uMode == 2) {
                    // Animated shimmering tropical ocean surface
                    float wave = sin(vLocal.x * 0.14 + uTime * 1.9) * cos(vLocal.z * 0.12 + uTime * 1.4);
                    vec3 water = mix(uColor.rgb * 0.88, vec3(0.32, 0.78, 0.86), wave * 0.5 + 0.5);
                    gl_FragColor = vec4(water, uColor.a);
                } else {
                    gl_FragColor = vec4(vCol * uColor.rgb, uColor.a);
                }
            }
        """
    }
}
