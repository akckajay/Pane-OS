package com.paneos.app.shell

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs

/** Turns the whole screen into a touchpad and sends clicks at the cursor. */
class Mouse(
    private val send: (MotionEvent) -> Unit,
    private val width: () -> Float,
    private val height: () -> Float,
    private val speed: () -> Float
) {
    var x by mutableFloatStateOf(600f)
        private set
    var y by mutableFloatStateOf(400f)
        private set

    private val handler = Handler(Looper.getMainLooper())
    private var pressed = false
    private var pressTime = 0L
    private var lastX = 0f
    private var lastY = 0f
    private var travel = 0f
    private var lastTap = 0L
    private var dragArmed = false
    private var touchDrag = false

    private fun emit(action: Int) {
        send(MotionEvent.obtain(pressTime, SystemClock.uptimeMillis(), action, x, y, 0))
    }

    fun press() {
        if (pressed) return
        pressed = true
        pressTime = SystemClock.uptimeMillis()
        emit(MotionEvent.ACTION_DOWN)
    }

    fun release() {
        if (!pressed) return
        emit(MotionEvent.ACTION_UP)
        pressed = false
    }

    private fun click() {
        if (pressed) return
        press()
        handler.postDelayed({ release() }, 30)
    }

    fun onTouch(e: MotionEvent) {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = e.x
                lastY = e.y
                travel = 0f
                dragArmed = SystemClock.uptimeMillis() - lastTap < 300
            }
            MotionEvent.ACTION_POINTER_DOWN -> travel = 1000f
            MotionEvent.ACTION_MOVE -> {
                val dx = e.x - lastX
                val dy = e.y - lastY
                lastX = e.x
                lastY = e.y
                travel += abs(dx) + abs(dy)
                if (dragArmed && !pressed && travel > 16f) {
                    touchDrag = true
                    press()
                }
                x = (x + dx * speed()).coerceIn(0f, width() - 1f)
                y = (y + dy * speed()).coerceIn(0f, height() - 1f)
                if (pressed) emit(MotionEvent.ACTION_MOVE)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (touchDrag) {
                    release()
                    touchDrag = false
                } else if (e.actionMasked == MotionEvent.ACTION_UP &&
                    travel < 24f && e.eventTime - e.downTime < 250
                ) {
                    click()
                    lastTap = SystemClock.uptimeMillis()
                }
            }
        }
    }
}
