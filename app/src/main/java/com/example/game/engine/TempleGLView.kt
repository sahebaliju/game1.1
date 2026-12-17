package com.example.game.engine

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import kotlin.math.abs

class TempleGLView(
    context: Context,
    private val renderer: TempleGLRenderer,
    private val onSwipeLeft: () -> Unit,
    private val onSwipeRight: () -> Unit,
    private val onSwipeUp: () -> Unit,
    private val onSwipeDown: () -> Unit,
    private val sensitivityProvider: () -> Float
) : GLSurfaceView(context) {

    private var downX = 0f
    private var downY = 0f
    private var gestureHandled = false

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        isFocusable = true
        isFocusableInTouchMode = true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val sens = sensitivityProvider().coerceIn(0.5f, 2.0f)
        val thresholdPx = (22f / sens) * resources.displayMetrics.density
        val upFlickThresholdPx = (14f / sens) * resources.displayMetrics.density

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                gestureHandled = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (gestureHandled) return true
                val dx = event.x - downX
                val dy = event.y - downY
                if (abs(dx) > thresholdPx || abs(dy) > thresholdPx) {
                    gestureHandled = true
                    if (abs(dx) > abs(dy)) {
                        if (dx > 0f) onSwipeRight() else onSwipeLeft()
                    } else {
                        if (dy < 0f) onSwipeUp() else onSwipeDown()
                    }
                    downX = event.x
                    downY = event.y
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!gestureHandled) {
                    val dx = event.x - downX
                    val dy = event.y - downY
                    if (abs(dx) > upFlickThresholdPx || abs(dy) > upFlickThresholdPx) {
                        if (abs(dx) > abs(dy)) {
                            if (dx > 0f) onSwipeRight() else onSwipeLeft()
                        } else {
                            if (dy < 0f) onSwipeUp() else onSwipeDown()
                        }
                    }
                }
                gestureHandled = false
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                gestureHandled = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
