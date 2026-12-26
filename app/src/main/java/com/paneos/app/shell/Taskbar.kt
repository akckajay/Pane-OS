package com.paneos.app.shell

import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private fun barApps(state: DesktopState): List<String> {
    val pinned = listOf("Widgets", "Start", "Search", "Task view", "File Explorer", "Notepad", "Settings")
    val running = state.windows.filter { it.desk == state.desk }.map { it.app }.distinct()
    return pinned + running.filter { it !in pinned }
}

@Composable
fun Taskbar(state: DesktopState, modifier: Modifier) {
    val surface = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    if (state.vertical) {
        Box(modifier.width(state.barSize.dp).fillMaxHeight().background(surface)) {
            Column(
                Modifier
                    .align(if (state.centered) Alignment.Center else Alignment.TopCenter)
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                barApps(state).filter { it != "Search" }.take(8).forEach { BarIcon(state, it) }
            }
            Tray(state, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp), true)
        }
    } else {
        Box(modifier.fillMaxWidth().height(state.barSize.dp).background(surface)) {
            Row(
                Modifier
                    .align(if (state.centered) Alignment.Center else Alignment.CenterStart)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                barApps(state).forEach { BarIcon(state, it) }
            }
            Tray(state, Modifier.align(Alignment.CenterEnd).padding(end = 12.dp), false)
        }
    }
}

@Composable
private fun BarIcon(state: DesktopState, name: String) {
    val box = state.barSize - 6f
    Box(
        Modifier
            .size(box.dp)
            .pointerInput(name) {
                detectTapGestures(onTap = {
                    when (name) {
                        "Start", "Search" -> state.toggle("start")
                        "Task view" -> state.toggle("tasks")
                        "Widgets" -> state.toggle("widgets")
                        else -> state.activate(name)
                    }
                })
            },
        contentAlignment = Alignment.Center
    ) {
        AppIcon(name, if (state.barSize < 48f) 20 else 26)
        val running = state.windows.any { it.app == name && it.desk == state.desk }
        if (running) {
            val current = state.active()?.app == name
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .size(if (current) 16.dp else 6.dp, 3.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun Tray(state: DesktopState, modifier: Modifier, vertical: Boolean) {
    val context = LocalContext.current
    val info by produceState(Triple("", "", 0)) {
        val battery = context.getSystemService(BatteryManager::class.java)
        while (true) {
            val now = Date()
            value = Triple(
                SimpleDateFormat("h:mm a", Locale.getDefault()).format(now),
                SimpleDateFormat("dd-MM-yy", Locale.getDefault()).format(now),
                battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            )
            delay(5000)
        }
    }
    val color = MaterialTheme.colorScheme.onSurface
    val small = if (vertical) 9.sp else 11.sp
    Column(modifier, horizontalAlignment = if (vertical) Alignment.CenterHorizontally else Alignment.End) {
        Text(
            info.first, color = color, fontSize = small, maxLines = 1,
            modifier = Modifier.pointerInput(Unit) { detectTapGestures(onTap = { state.toggle("notify") }) }
        )
        Text(
            if (vertical) "${info.third}%" else "${info.second}   ${info.third}%",
            color = color, fontSize = small, maxLines = 1,
            modifier = Modifier.pointerInput(Unit) { detectTapGestures(onTap = { state.toggle("quick") }) }
        )
    }
}
