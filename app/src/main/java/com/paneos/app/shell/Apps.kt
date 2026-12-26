package com.paneos.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** App name to the phase that fills it in. */
val APP_PHASE = linkedMapOf(
    "File Explorer" to 5, "Notepad" to 5, "Settings" to 6, "Calculator" to 7,
    "Paint" to 7, "Photos" to 7, "Clock" to 7, "Terminal" to 7, "Media player" to 8,
    "Browser" to 8, "Camera" to 8, "Task Manager" to 8,
    "This PC" to 5, "Recycle Bin" to 5, "User folder" to 5
)

@Composable
fun AppIcon(name: String, units: Int) {
    if (name in ICONS || name == "Start" || name == "Search" || name == "Task view") {
        Glyph(name, units)
        return
    }
    val colors = listOf(0xFF2A9DF4, 0xFFE8833A, 0xFF3BA776, 0xFF8E6BD1, 0xFFD1587A, 0xFF4F7C92)
    val index = APP_PHASE.keys.indexOf(name).coerceAtLeast(0)
    Box(
        Modifier.size(units.dp).background(Color(colors[index % colors.size]), RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(name.take(1), color = Color.White, fontSize = (units * 0.55f).sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun AppContent(state: DesktopState, app: String) {
    val ink = MaterialTheme.colorScheme.onSurface
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(app, color = ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        if (app == "This PC") {
            listOf("Local disk (C:)", "Desktop", "Documents", "Downloads", "Pictures", "Music", "Videos")
                .forEach { Text(it, color = ink) }
        }
        Text("Full app arrives in Phase ${APP_PHASE[app] ?: 8}.", color = ink.copy(alpha = 0.6f))
    }
}
