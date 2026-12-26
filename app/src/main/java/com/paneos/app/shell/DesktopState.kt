package com.paneos.app.shell

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

const val CELL_W = 88f
const val CELL_H = 96f
val ICONS = listOf("This PC", "Recycle Bin", "User folder")

class MenuItem(val label: String, val action: () -> Unit)
class Menu(val x: Float, val y: Float, val items: List<MenuItem>)

class Win(val id: Int, val app: String, desk: Int) {
    var x by mutableFloatStateOf(0f)
    var y by mutableFloatStateOf(0f)
    var w by mutableFloatStateOf(520f)
    var h by mutableFloatStateOf(340f)
    var z by mutableFloatStateOf(0f)
    var minimised by mutableStateOf(false)
    var snap by mutableStateOf("")
    var desk by mutableIntStateOf(desk)
}

class DesktopState(private val prefs: SharedPreferences) {
    var side by mutableStateOf(prefs.getString("side", "Bottom") ?: "Bottom")
    var small by mutableStateOf(prefs.getBoolean("small", false))
    var centered by mutableStateOf(prefs.getBoolean("centered", true))
    var speed by mutableFloatStateOf(prefs.getFloat("speed", 1.6f))
    var showOnStartup by mutableStateOf(prefs.getBoolean("tutorial", true))
    var showTutorial by mutableStateOf(prefs.getBoolean("tutorial", true))
    var menu by mutableStateOf<Menu?>(null)
    var panel by mutableStateOf("")
    var screen by mutableStateOf("desktop")
    var message by mutableStateOf<String?>(null)
    var selected by mutableStateOf<String?>(null)
    var preview by mutableStateOf("")
    val positions = mutableStateMapOf<String, Offset>()
    val windows = mutableStateListOf<Win>()
    var desk by mutableIntStateOf(0)
    var desks by mutableIntStateOf(prefs.getInt("desks", 1))
    var brightness by mutableFloatStateOf(1f)
    var volume by mutableFloatStateOf(0.5f)
    val toggles = mutableStateMapOf<String, Boolean>()
    val notices = mutableStateListOf("Welcome to PaneOS", "Tip: right-click a title bar to snap a window")

    var areaW by mutableFloatStateOf(1280f)
    var areaH by mutableFloatStateOf(528f)
    private var nextId = 1
    private var topZ = 1f

    init {
        ICONS.forEachIndexed { i, name ->
            positions[name] = Offset(prefs.getFloat("$name.x", 0f), prefs.getFloat("$name.y", i * CELL_H))
        }
        prefs.getString("windows", "")!!.split(";").forEach { entry ->
            val p = entry.split(",")
            if (p.size == 8) {
                val win = Win(nextId++, p[0], p[7].toInt())
                win.x = p[1].toFloat()
                win.y = p[2].toFloat()
                win.w = p[3].toFloat()
                win.h = p[4].toFloat()
                win.minimised = p[5].toBoolean()
                win.snap = p[6]
                win.z = topZ++
                windows.add(win)
            }
        }
    }

    val vertical get() = side == "Left" || side == "Right"
    val barSize get() = if (small && !vertical) 36f else 48f
    val left get() = if (side == "Left") barSize else 0f
    val top get() = if (side == "Top") barSize else 0f

    fun save() {
        val edit = prefs.edit()
            .putString("side", side)
            .putBoolean("small", small)
            .putBoolean("centered", centered)
            .putFloat("speed", speed)
            .putBoolean("tutorial", showOnStartup)
            .putInt("desks", desks)
            .putString("windows", windows.sortedBy { it.z }.joinToString(";") {
                "${it.app},${it.x},${it.y},${it.w},${it.h},${it.minimised},${it.snap},${it.desk}"
            })
        positions.forEach { (name, p) -> edit.putFloat("$name.x", p.x).putFloat("$name.y", p.y) }
        edit.apply()
    }

    fun closeAll() {
        menu = null
        panel = ""
        message = null
        selected = null
    }

    fun toggle(name: String) {
        val next = if (panel == name) "" else name
        closeAll()
        panel = next
    }

    fun active(): Win? = windows.filter { it.desk == desk && !it.minimised }.maxByOrNull { it.z }

    fun focus(win: Win) {
        win.minimised = false
        if (win.z != topZ - 1f) win.z = topZ++
    }

    fun open(app: String) {
        closeAll()
        val win = Win(nextId++, app, desk)
        val step = (windows.size % 6) * 28f
        win.w = 520f.coerceAtMost(areaW)
        win.h = 340f.coerceAtMost(areaH)
        win.x = (120f + step).coerceAtMost(areaW - win.w)
        win.y = (30f + step).coerceAtMost(areaH - win.h)
        win.z = topZ++
        windows.add(win)
        save()
    }

    /** Taskbar click: open, focus or minimise. */
    fun activate(app: String) {
        val win = windows.filter { it.app == app && it.desk == desk }.maxByOrNull { it.z }
        closeAll()
        when {
            win == null -> open(app)
            win == active() -> { win.minimised = true; save() }
            else -> { focus(win); save() }
        }
    }

    fun close(win: Win) {
        windows.remove(win)
        save()
    }

    fun bounds(snap: String, win: Win): Rect {
        val hw = areaW / 2
        val hh = areaH / 2
        return when (snap) {
            "max" -> Rect(0f, 0f, areaW, areaH)
            "left" -> Rect(0f, 0f, hw, areaH)
            "right" -> Rect(hw, 0f, areaW, areaH)
            "tl" -> Rect(0f, 0f, hw, hh)
            "tr" -> Rect(hw, 0f, areaW, hh)
            "bl" -> Rect(0f, hh, hw, areaH)
            "br" -> Rect(hw, hh, areaW, areaH)
            else -> {
                val x = win.x.coerceIn(80f - win.w, (areaW - 80f).coerceAtLeast(80f - win.w))
                val y = win.y.coerceIn(0f, (areaH - 32f).coerceAtLeast(0f))
                Rect(x, y, x + win.w, y + win.h)
            }
        }
    }

    fun snapTo(win: Win, snap: String) {
        win.snap = snap
        save()
    }

    fun addDesk() {
        desks++
        desk = desks - 1
        save()
    }

    fun removeDesk(index: Int) {
        if (desks == 1) return
        windows.forEach { if (it.desk >= index && it.desk > 0) it.desk -= 1 }
        desks--
        desk = desk.coerceAtMost(desks - 1)
        save()
    }

    fun rightClick(x: Float, y: Float, screenWidth: Float) {
        if (screen != "desktop") return
        val wasPanel = panel.isNotEmpty()
        closeAll()
        if (wasPanel) return
        val onBar = when (side) {
            "Top" -> y < barSize
            "Left" -> x < barSize
            "Right" -> x > screenWidth - barSize
            else -> y > 576f - barSize
        }
        val at = Offset(x - left, y - top)
        val win = windows.filter { it.desk == desk && !it.minimised }
            .sortedByDescending { it.z }
            .firstOrNull { bounds(it.snap, it).contains(at) }
        if (win != null && !onBar) {
            focus(win)
            if (at.y < bounds(win.snap, win).top + 32f) {
                menu = Menu(x, y, listOf(
                    "Restore" to "", "Maximise" to "max", "Left half" to "left", "Right half" to "right",
                    "Top left" to "tl", "Top right" to "tr", "Bottom left" to "bl", "Bottom right" to "br"
                ).map { (label, snap) -> MenuItem(label) { snapTo(win, snap) } } + listOf(
                    MenuItem("Minimise") { win.minimised = true; save() },
                    MenuItem("Close") { close(win) }
                ))
            }
            return
        }
        val icon = ICONS.firstOrNull { name ->
            val p = positions.getValue(name)
            at.x in p.x..(p.x + CELL_W) && at.y in p.y..(p.y + CELL_H)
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
