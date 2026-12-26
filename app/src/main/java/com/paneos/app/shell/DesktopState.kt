package com.paneos.app.shell

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset

const val CELL_W = 88f
const val CELL_H = 96f
val ICONS = listOf("This PC", "Recycle Bin", "User folder")

class MenuItem(val label: String, val action: () -> Unit)
class Menu(val x: Float, val y: Float, val items: List<MenuItem>)

class DesktopState(private val prefs: SharedPreferences) {
    var side by mutableStateOf(prefs.getString("side", "Bottom") ?: "Bottom")
    var small by mutableStateOf(prefs.getBoolean("small", false))
    var centered by mutableStateOf(prefs.getBoolean("centered", true))
    var speed by mutableFloatStateOf(prefs.getFloat("speed", 1.6f))
    var showOnStartup by mutableStateOf(prefs.getBoolean("tutorial", true))
    var showTutorial by mutableStateOf(prefs.getBoolean("tutorial", true))
    var menu by mutableStateOf<Menu?>(null)
    var startOpen by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)
    var selected by mutableStateOf<String?>(null)
    val positions = mutableStateMapOf<String, Offset>()

    init {
        ICONS.forEachIndexed { i, name ->
            positions[name] = Offset(
                prefs.getFloat("$name.x", 0f),
                prefs.getFloat("$name.y", i * CELL_H)
            )
        }
    }

    val vertical get() = side == "Left" || side == "Right"
    val barSize get() = if (small && !vertical) 36f else 48f
    private val left get() = if (side == "Left") barSize else 0f
    private val top get() = if (side == "Top") barSize else 0f

    fun save() {
        val edit = prefs.edit()
            .putString("side", side)
            .putBoolean("small", small)
            .putBoolean("centered", centered)
            .putFloat("speed", speed)
            .putBoolean("tutorial", showOnStartup)
        positions.forEach { (name, p) ->
            edit.putFloat("$name.x", p.x).putFloat("$name.y", p.y)
        }
        edit.apply()
    }

    fun closeAll() {
        menu = null
        startOpen = false
        message = null
        selected = null
    }

    fun open(name: String) {
        message = "$name opens in Phase 3 (window system)"
    }

    fun rightClick(x: Float, y: Float, screenWidth: Float) {
        closeAll()
        val onBar = when (side) {
            "Top" -> y < barSize
            "Left" -> x < barSize
            "Right" -> x > screenWidth - barSize
            else -> y > 576f - barSize
        }
        val icon = ICONS.firstOrNull { name ->
            val p = positions.getValue(name)
            x - left in p.x..(p.x + CELL_W) && y - top in p.y..(p.y + CELL_H)
        }
        val items = if (icon != null && !onBar) {
            selected = icon
            listOf(
                MenuItem("Open") { open(icon) },
                MenuItem("Properties") { message = "$icon: a PaneOS system item" }
            )
        } else {
            listOf("Bottom", "Top", "Left", "Right").map { s ->
                MenuItem("Taskbar: $s" + if (s == side) "  ✓" else "") { side = s; save() }
            } + listOf(
                MenuItem("Small taskbar: " + onOff(small)) { small = !small; save() },
                MenuItem("Centre icons: " + onOff(centered)) { centered = !centered; save() },
                MenuItem("Cursor speed: " + speedName()) {
                    speed = when (speed) { 1.6f -> 2.4f; 2.4f -> 1f; else -> 1.6f }
                    save()
                },
                MenuItem("Show tutorial") { showTutorial = true }
            )
        }
        menu = Menu(x, y, items)
    }

    private fun onOff(value: Boolean) = if (value) "On" else "Off"
    private fun speedName() = when (speed) { 1f -> "Slow"; 2.4f -> "Fast"; else -> "Normal" }
}
