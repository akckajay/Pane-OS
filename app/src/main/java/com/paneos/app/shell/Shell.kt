package com.paneos.app.shell

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val Corner = RoundedCornerShape(8.dp)

@Composable
fun Shell(state: DesktopState, mouse: Mouse) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF001E4D), Color(0xFF0067C0))))
    ) {
        val screenW = maxWidth.value
        val pad = Modifier.padding(
            start = if (state.side == "Left") state.barSize.dp else 0.dp,
            end = if (state.side == "Right") state.barSize.dp else 0.dp,
            top = if (state.side == "Top") state.barSize.dp else 0.dp,
            bottom = if (state.side == "Bottom") state.barSize.dp else 0.dp
        )
        Desktop(state, pad)
        BoxWithConstraints(pad.fillMaxSize()) {
            state.areaW = maxWidth.value
            state.areaH = maxHeight.value
            WindowLayer(state, mouse)
        }
        val edge = when (state.side) {
            "Top" -> Alignment.TopCenter
            "Left" -> Alignment.CenterStart
            "Right" -> Alignment.CenterEnd
            else -> Alignment.BottomCenter
        }
        Taskbar(state, Modifier.align(edge))

        Panels(state)
        state.message?.let {
            Panel(it, Modifier.align(Alignment.Center).size(360.dp, 120.dp))
        }
        state.menu?.let { ContextMenu(state, it, screenW) }
        PowerScreen(state)
        if (state.toggles["Night light"] == true) Box(Modifier.fillMaxSize().background(Color(0x33FF8A00)))
        if (state.brightness < 1f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 1f - state.brightness)))
        }

        if (state.showTutorial) Tutorial(state) else Cursor(mouse)
    }
}

@Composable
private fun Desktop(state: DesktopState, modifier: Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onTap = { state.closeAll() }) }
    ) {
        val maxX = (maxWidth.value - CELL_W).coerceAtLeast(0f)
        val maxY = (maxHeight.value - CELL_H).coerceAtLeast(0f)
        ICONS.forEach { name ->
            val p = state.positions.getValue(name)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset(p.x.coerceIn(0f, maxX).dp, p.y.coerceIn(0f, maxY).dp)
                    .size(CELL_W.dp, CELL_H.dp)
                    .background(
                        if (state.selected == name) Color(0x40FFFFFF) else Color.Transparent,
                        RoundedCornerShape(4.dp)
                    )
                    .pointerInput(name) {
                        detectTapGestures(
                            onPress = { state.closeAll(); state.selected = name },
                            onDoubleTap = { state.open(name) },
                            onTap = {}
                        )
                    }
                    .pointerInput(name, maxX, maxY) {
                        var start = Offset.Zero
                        detectDragGestures(
                            onDragStart = { start = state.positions.getValue(name) },
                            onDragEnd = {
                                val now = state.positions.getValue(name)
                                val snapped = Offset(
                                    ((now.x / CELL_W).roundToInt() * CELL_W).coerceIn(0f, maxX),
                                    ((now.y / CELL_H).roundToInt() * CELL_H).coerceIn(0f, maxY)
                                )
                                val taken = ICONS.any { it != name && state.positions[it] == snapped }
                                state.positions[name] = if (taken) start else snapped
                                state.save()
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                val now = state.positions.getValue(name)
                                state.positions[name] = Offset(
                                    (now.x + amount.x.toDp().value).coerceIn(0f, maxX),
                                    (now.y + amount.y.toDp().value).coerceIn(0f, maxY)
                                )
                            }
                        )
                    }
                    .padding(top = 8.dp)
            ) {
                Glyph(name, 48)
                Text(name, color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 2)
            }
        }
    }
}

@Composable
private fun Panel(text: String, modifier: Modifier) {
    Box(
        modifier.shadow(16.dp, Corner).background(MaterialTheme.colorScheme.surface, Corner),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ContextMenu(state: DesktopState, menu: Menu, screenW: Float) {
    val width = 220f
    val height = menu.items.size * 32f + 8f
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(menu) { detectTapGestures(onTap = { state.menu = null }) }
    )
    Column(
        Modifier
            .offset(
                menu.x.coerceAtMost(screenW - width).coerceAtLeast(0f).dp,
                menu.y.coerceAtMost(576f - height).coerceAtLeast(0f).dp
            )
            .width(width.dp)
            .shadow(12.dp, Corner)
            .background(MaterialTheme.colorScheme.surface, Corner)
            .padding(4.dp)
    ) {
        menu.items.forEach { item ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .pointerInput(menu) {
                        detectTapGestures(onTap = { state.menu = null; item.action() })
                    }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(item.label, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun Tutorial(state: DesktopState) {
    Column(
        Modifier.fillMaxSize().background(Color(0xFFE2E2E2)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
    ) {
        val ink = Color(0xFF222222)
        Text("Tutorial: How to use the mouse", color = ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        listOf(
            "To move the mouse, swipe",
            "To left-click, press Volume Up or tap the screen",
            "To right-click, press Volume Down",
            "To drag, hold Volume Up and swipe"
        ).forEach { Text("•  $it", color = ink, fontSize = 18.sp) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = state.showOnStartup, onCheckedChange = { state.showOnStartup = it; state.save() })
            Text("Show on startup", color = ink, fontSize = 18.sp)
        }
        Button(onClick = { state.showTutorial = false }) { Text("Got it!") }
    }
}

@Composable
private fun Cursor(mouse: Mouse) {
    Canvas(Modifier.fillMaxSize()) {
        val k = size.height / 576f
        val x = mouse.x
        val y = mouse.y
        val arrow = Path().apply {
            moveTo(x, y)
            lineTo(x, y + 20 * k)
            lineTo(x + 5 * k, y + 15 * k)
            lineTo(x + 8 * k, y + 22 * k)
            lineTo(x + 12 * k, y + 20 * k)
            lineTo(x + 9 * k, y + 14 * k)
            lineTo(x + 15 * k, y + 14 * k)
            close()
        }
        drawPath(arrow, Color.White)
        drawPath(arrow, Color.Black, style = Stroke(1.2f * k))
    }
}
