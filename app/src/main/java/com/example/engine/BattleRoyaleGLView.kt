package com.example.engine

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Fullscreen OpenGL ES 2.0 SurfaceView with smooth drag-to-look camera controls.
 * Multi-touch safe: ignores touches handled by overlay Compose buttons/joystick.
 */
class BattleRoyaleGLSurfaceView(
    context: Context,
    private val sim: GameSimulation,
    onHudTick: () -> Unit
) : GLSurfaceView(context) {

    private var lookPointerId = -1
    private var lastX = 0f
    private var lastY = 0f

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        setRenderer(TahsinGLRenderer(sim, onHudTick))
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val sens = 0.22f * sim.settings.sensitivity
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val idx = event.actionIndex
                if (lookPointerId == -1) {
                    lookPointerId = event.getPointerId(idx)
                    lastX = event.getX(idx)
                    lastY = event.getY(idx)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val idx = event.findPointerIndex(lookPointerId)
                if (idx >= 0) {
                    val nx = event.getX(idx)
                    val ny = event.getY(idx)
                    val dx = nx - lastX
                    val dy = ny - lastY
                    lastX = nx
                    lastY = ny
                    sim.addLookDelta(dx * sens, dy * sens * 0.72f)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                val idx = event.actionIndex
                if (event.getPointerId(idx) == lookPointerId || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                    lookPointerId = -1
                }
            }
        }
        return true
    }
}

@Composable
fun BattleRoyale3DViewport(
    sim: GameSimulation,
    onHudTick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glView = remember(sim) {
        BattleRoyaleGLSurfaceView(context, sim, onHudTick)
    }

    DisposableEffect(glView) {
        glView.onResume()
        onDispose {
            glView.onPause()
        }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier
    )
}
