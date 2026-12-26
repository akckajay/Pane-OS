package com.paneos.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private val Shape = RoundedCornerShape(8.dp)

@Composable
fun BoxScope.Panels(state: DesktopState) {
    if (state.panel.isEmpty()) return
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onTap = { state.closeAll() }) })

    val near = when (state.side) {
        "Top" -> Alignment.TopCenter
        "Left" -> Alignment.CenterStart
        "Right" -> Alignment.CenterEnd
        else -> Alignment.BottomCenter
    }
    val corner = when (state.side) {
        "Top" -> Alignment.TopEnd
        "Left" -> Alignment.BottomStart
        else -> Alignment.BottomEnd
    }
    val bar = (state.barSize + 8f).dp
    val gap = Modifier.padding(
        start = if (state.side == "Left") bar else 8.dp,
        end = if (state.side == "Right") bar else 8.dp,
        top = if (state.side == "Top") bar else 8.dp,
        bottom = if (state.side == "Bottom") bar else 8.dp
    )
    val (align, size) = when (state.panel) {
        "start" -> near to Modifier.size(560.dp, 460.dp)
        "quick" -> corner to Modifier.size(320.dp, 300.dp)
        "notify" -> corner to Modifier.size(320.dp, 440.dp)
        "widgets" -> Alignment.CenterStart to Modifier.size(420.dp, 460.dp)
        else -> Alignment.Center to Modifier.size(760.dp, 360.dp)
    }
    Box(
        Modifier
            .align(align)
            .then(gap)
            .then(size)
            .shadow(20.dp, Shape)
            .background(MaterialTheme.colorScheme.surface, Shape)
            .pointerInput(Unit) { detectTapGestures(onTap = {}) }
    ) {
        when (state.panel) {
            "start" -> StartMenu(state)
            "quick" -> QuickSettings(state)
            "notify" -> Notifications(state)
            "widgets" -> Widgets()
            else -> TaskView(state)
        }
    }
}

@Composable
private fun Chip(text: String, on: Boolean, modifier: Modifier = Modifier, action: () -> Unit) {
    val latest by rememberUpdatedState(action)
    Box(
        modifier
            .background(
                if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                RoundedCornerShape(4.dp)
            )
            .pointerInput(Unit) { detectTapGestures(onTap = { latest() }) }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickSettings(state: DesktopState) {
    val ink = MaterialTheme.colorScheme.onSurface
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Wi-Fi", "Bluetooth", "Flight mode", "Energy saver", "Night light", "Accessibility")
            .chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { name ->
                        val on = state.toggles[name] == true
                        Chip(name, on, Modifier.width(140.dp)) { state.toggles[name] = !on }
                    }
                }
            }
        Text("Brightness", color = ink)
        Slider(value = state.brightness, onValueChange = { state.brightness = it }, valueRange = 0.3f..1f)
        Text("Volume (simulated)", color = ink)
        Slider(value = state.volume, onValueChange = { state.volume = it })
    }
}

@Composable
private fun Notifications(state: DesktopState) {
    val ink = MaterialTheme.colorScheme.onSurface
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val dnd = state.toggles["Do not disturb"] == true
            Chip("Do not disturb", dnd) { state.toggles["Do not disturb"] = !dnd }
            Chip("Clear all", false) { state.notices.clear() }
        }
        if (state.notices.isEmpty()) Text("No new notifications", color = ink)
        state.notices.forEach { Text("• $it", color = ink) }
        Month()
        FocusTimer()
    }
}

@Composable
private fun Month() {
    val ink = MaterialTheme.colorScheme.onSurface
    val today = remember { Calendar.getInstance() }
    val first = (today.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
    val blanks = first.get(Calendar.DAY_OF_WEEK) - 1
    val days = today.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = List(blanks) { "" } + (1..days).map { "$it" }
    Text(
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(today.time),
        color = ink, fontWeight = FontWeight.SemiBold
    )
    Column {
        (listOf("S", "M", "T", "W", "T", "F", "S") + cells).chunked(7).forEach { week ->
            Row {
                week.forEach { day ->
                    Text(
                        day,
                        color = if (day == "${today.get(Calendar.DAY_OF_MONTH)}") MaterialTheme.colorScheme.primary else ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(40.dp).padding(vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusTimer() {
    var left by remember { mutableStateOf(0) }
    LaunchedEffect(left > 0) {
        while (left > 0) {
            delay(1000)
            left -= 1
        }
    }
    val label = if (left > 0) "Focus %d:%02d (tap to stop)".format(left / 60, left % 60) else "Start 25 min focus"
    Chip(label, left > 0) { left = if (left > 0) 0 else 25 * 60 }
}

@Composable
private fun Widgets() {
    val ink = MaterialTheme.colorScheme.onSurface
    val time by produceState("") {
        while (true) {
            value = SimpleDateFormat("h:mm:ss a", Locale.getDefault()).format(Date())
            delay(1000)
        }
    }
    var done by remember { mutableStateOf(setOf<String>()) }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Widgets", color = ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text(time, color = ink, fontSize = 28.sp)
        Text("Weather (sample): 26°C, clear", color = ink)
        Text("To-do (sample)", color = ink, fontWeight = FontWeight.SemiBold)
        listOf("Test windows", "Try search", "Snap two apps").forEach { task ->
            Chip((if (task in done) "✓ " else "○ ") + task, false, Modifier.fillMaxWidth()) {
                done = if (task in done) done - task else done + task
            }
        }
    }
}

@Composable
private fun TaskView(state: DesktopState) {
    val ink = MaterialTheme.colorScheme.onSurface
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Open windows", color = ink, fontWeight = FontWeight.SemiBold)
        val here = state.windows.filter { it.desk == state.desk }
        if (here.isEmpty()) Text("Nothing open. Use Start to open an app.", color = ink)
        here.chunked(4).take(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { win ->
                    Column(
                        Modifier
                            .size(170.dp, 90.dp)
                            .background(MaterialTheme.colorScheme.background, Shape)
                            .pointerInput(win.id) {
                                detectTapGestures(onTap = { state.focus(win); state.closeAll() })
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AppIcon(win.app, 32)
                        Text(win.app, color = ink)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(state.desks) { i ->
                Chip("Desktop ${i + 1}", i == state.desk) { state.desk = i }
            }
            if (state.desks < 4) Chip("+ New", false) { state.addDesk() }
            if (state.desks > 1) Chip("Close this", false) { state.removeDesk(state.desk) }
        }
    }
}

/** Lock, sleep and boot screens. */
@Composable
fun PowerScreen(state: DesktopState) {
    if (state.screen == "desktop") return
    if (state.screen == "boot") {
        LaunchedEffect(Unit) {
            delay(2000)
            state.screen = "lock"
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(if (state.screen == "lock") Color(0xFF00285E) else Color.Black)
            .pointerInput(state.screen) {
                detectTapGestures(onTap = { if (state.screen != "boot") state.screen = "desktop" })
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (state.screen == "boot") Text("PaneOS\n● ● ●", color = Color.White, fontSize = 32.sp, textAlign = TextAlign.Center)
        if (state.screen == "lock") {
            Text(SimpleDateFormat("h:mm", Locale.getDefault()).format(Date()), color = Color.White, fontSize = 68.sp)
            Text("Click to unlock", color = Color.White)
        }
    }
}
