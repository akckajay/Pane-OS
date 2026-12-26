package com.paneos.app

import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.paneos.app.shell.DesktopState
import com.paneos.app.shell.Mouse
import com.paneos.app.shell.Shell
import com.paneos.app.theme.PaneTheme

class MainActivity : ComponentActivity() {
    private lateinit var state: DesktopState
    private lateinit var mouse: Mouse

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        state = DesktopState(getSharedPreferences("paneos", MODE_PRIVATE))
        mouse = Mouse(
            send = { inject(it) },
            width = { window.decorView.width.toFloat() },
            height = { window.decorView.height.toFloat() },
            speed = { state.speed },
            wheel = { scroll(it) }
        )
        setContent {
            PaneTheme {
                DesktopCanvas {
                    ProvideTextStyle(TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp)) {
                        Shell(state, mouse)
                    }
                }
            }
        }
    }

    private fun inject(event: MotionEvent) {
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        super.dispatchTouchEvent(event)
        event.recycle()
    }

    private fun scroll(event: MotionEvent) {
        super.dispatchGenericMotionEvent(event)
        event.recycle()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (state.showTutorial) return super.dispatchTouchEvent(ev)
        mouse.onTouch(ev)
        return true
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (!state.showTutorial) {
            val down = event.action == KeyEvent.ACTION_DOWN
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    if (!down) mouse.release() else if (event.repeatCount == 0) mouse.press()
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    if (down && event.repeatCount == 0) {
                        val scale = window.decorView.height / 576f
                        state.rightClick(mouse.x / scale, mouse.y / scale, window.decorView.width / scale)
                    }
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) {
            mouse.release()
            return
        }
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}

/** Scales the screen so the desktop is always 576 units high. */
@Composable
fun DesktopCanvas(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = Density(constraints.maxHeight / 576f, 1f)
        CompositionLocalProvider(LocalDensity provides density) { content() }
    }
}
