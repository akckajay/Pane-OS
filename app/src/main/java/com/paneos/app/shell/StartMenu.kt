package com.paneos.app.shell

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val SETTINGS = listOf("Display", "Sound", "Bluetooth", "Wi-Fi", "Personalisation", "Taskbar", "Accounts")

/** Letters in order, or one wrong letter. */
private fun matches(name: String, query: String): Boolean {
    val n = name.lowercase()
    val q = query.lowercase().trim()
    if (n.contains(q)) return true
    if (q.length < 3 || q.length > n.length) return false
    return (0..n.length - q.length).any { start ->
        q.indices.count { q[it] != n[start + it] } <= 1
    }
}

@Composable
fun StartMenu(state: DesktopState) {
    var query by remember { mutableStateOf("") }
    val ink = MaterialTheme.colorScheme.onSurface
    val keyboard = LocalSoftwareKeyboardController.current
    DisposableEffect(Unit) { onDispose { keyboard?.hide() } }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = TextStyle(color = ink),
            cursorBrush = SolidColor(ink),
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(4.dp))
                .padding(10.dp),
            decorationBox = { field ->
                Box {
                    if (query.isEmpty()) Text("Search apps and settings", color = ink.copy(alpha = 0.5f))
                    field()
                }
            }
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 12.dp)
        ) {
            if (query.isBlank()) {
                Text("Pinned", color = ink, fontWeight = FontWeight.SemiBold)
                APP_PHASE.keys.take(12).chunked(6).forEach { row ->
                    Row(Modifier.padding(top = 8.dp)) {
                        row.forEach { app ->
                            Column(
                                Modifier
                                    .width(86.dp)
                                    .pointerInput(app) { detectTapGestures(onTap = { state.open(app) }) }
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AppIcon(app, 34)
                                Text(app, color = ink, maxLines = 1)
                            }
                        }
                    }
                }
                Text("All apps", color = ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
                APP_PHASE.keys.sorted().forEach { app -> ResultRow(app, "App") { state.open(app) } }
            } else {
                val apps = APP_PHASE.keys.filter { matches(it, query) }
                val settings = SETTINGS.filter { matches(it, query) }
                apps.forEach { app -> ResultRow(app, "App") { state.open(app) } }
                settings.forEach { s -> ResultRow(s, "Setting") { state.open("Settings") } }
                if (apps.isEmpty() && settings.isEmpty()) Text("No results. Try another word.", color = ink)
            }
        }
        PowerRow(state)
    }
}

@Composable
private fun ResultRow(name: String, type: String, action: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(name) { detectTapGestures(onTap = { action() }) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(if (type == "Setting") "Settings" else name, 22)
        Text("  $name", color = ink)
        Spacer(Modifier.weight(1f))
        Text(type, color = ink.copy(alpha = 0.5f))
    }
}

@Composable
private fun PowerRow(state: DesktopState) {
    val context = LocalContext.current
    val ink = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("User", color = ink)
        Row {
            listOf("Lock", "Sleep", "Restart", "Shut down").forEach { label ->
                Text(
                    label,
                    color = ink,
                    modifier = Modifier
                        .pointerInput(label) {
                            detectTapGestures(onTap = {
                                state.closeAll()
                                when (label) {
                                    "Lock" -> state.screen = "lock"
                                    "Sleep" -> state.screen = "sleep"
                                    "Restart" -> state.screen = "boot"
                                    else -> { state.save(); (context as? Activity)?.finishAffinity() }
                                }
                                Unit
                            })
                        }
                        .padding(10.dp)
                )
            }
        }
    }
}
