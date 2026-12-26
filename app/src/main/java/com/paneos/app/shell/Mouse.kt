package com.paneos.app.shell

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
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
    private val speed: () -> Float,
    private val wheel: (MotionEvent) -> Unit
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
    private var twoFingers = false
    private var lastScrollY = 0f

    private fun scroll(amount: Float) {
        val props = MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_MOUSE }
        val coords = MotionEvent.PointerCoords().also {
            it.x = x
            it.y = y
            it.setAxisValue(MotionEvent.AXIS_VSCROLL, amount)
        }
        val now = SystemClock.uptimeMillis()
        wheel(
            MotionEvent.obtain(
                now, now, MotionEvent.ACTION_SCROLL, 1, arrayOf(props), arrayOf(coords),
                0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0
            )
        )
    }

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
                twoFingers = false
                dragArmed = SystemClock.uptimeMillis() - lastTap < 300
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                travel = 1000f
                twoFingers = true
                lastScrollY = e.getY(0)
            }
            MotionEvent.ACTION_MOVE -> {
                if (twoFingers) {
                    if (e.pointerCount > 1) {
                        val moved = e.getY(0) - lastScrollY
                        lastScrollY = e.getY(0)
                        if (moved != 0f) scroll(moved / (height() / 576f * 64f))
                    }
                    return
                }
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
