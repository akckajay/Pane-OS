package com.paneos.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

@Composable
fun WindowLayer(state: DesktopState, mouse: Mouse) {
    if (state.preview.isNotEmpty()) {
        state.active()?.let { win ->
            val r = state.bounds(state.preview, win)
            Box(
                Modifier
                    .offset(r.left.dp, r.top.dp)
                    .size(r.width.dp, r.height.dp)
                    .padding(6.dp)
                    .background(Color(0x55FFFFFF), RoundedCornerShape(8.dp))
            )
        }
    }
    val active = state.active()
    state.windows.forEach { win ->
        if (win.desk == state.desk && !win.minimised) {
            key(win.id) { WindowFrame(state, mouse, win, win == active) }
        }
    }
}

@Composable
private fun WindowFrame(state: DesktopState, mouse: Mouse, win: Win, active: Boolean) {
    val r = state.bounds(win.snap, win)
    val shape = RoundedCornerShape(if (win.snap.isEmpty()) 8.dp else 0.dp)
    val ink = MaterialTheme.colorScheme.onSurface
    Box(
        Modifier
            .zIndex(win.z)
            .offset((r.left - 8f).dp, (r.top - 8f).dp)
            .size((r.width + 16f).dp, (r.height + 16f).dp)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(8.dp)
                .shadow(if (active) 18.dp else 6.dp, shape)
                .clip(shape)
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, Color(0x55808080), shape)
                .pointerInput(win.id) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        state.closeAll()
                        state.focus(win)
                    }
                }
                .pointerInput(win.id) { detectTapGestures(onTap = {}) }
        ) {
            Row(
                Modifier.fillMaxWidth().height(32.dp).background(MaterialTheme.colorScheme.surface),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(win.id) {
                            detectTapGestures(onDoubleTap = {
                                state.snapTo(win, if (win.snap == "max") "" else "max")
                            })
                        }
                        .pointerInput(win.id) {
                            detectDragGestures(
                                onDragStart = {
                                    val scale = density
                                    if (win.snap.isNotEmpty()) {
                                        win.x = mouse.x / scale - state.left - win.w / 2
                                        win.y = 0f
                                        win.snap = ""
                                    } else {
                                        val now = state.bounds("", win)
                                        win.x = now.left
                                        win.y = now.top
                                    }
                                },
                                onDragEnd = {
                                    if (state.preview.isNotEmpty()) win.snap = state.preview
                                    state.preview = ""
                                    state.save()
                                },
                                onDragCancel = { state.preview = "" },
                                onDrag = { change, amount ->
                                    change.consume()
                                    win.x += amount.x.toDp().value
                                    win.y += amount.y.toDp().value
                                    val cx = mouse.x / density - state.left
                                    val cy = mouse.y / density - state.top
                                    val l = cx < 16f
                                    val rt = cx > state.areaW - 16f
                                    val t = cy < 16f
                                    val b = cy > state.areaH - 16f
                                    state.preview = when {
                                        l && t -> "tl"
                                        rt && t -> "tr"
                                        l && b -> "bl"
                                        rt && b -> "br"
                                        l -> "left"
                                        rt -> "right"
                                        t -> "max"
                                        else -> ""
                                    }
                                }
                            )
                        }
                        .padding(start = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon(win.app, 18)
                    Text(
                        "  " + win.app,
                        color = ink.copy(alpha = if (active) 1f else 0.5f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Caption("—", ink) { win.minimised = true; state.save() }
                Caption(if (win.snap == "max") "❐" else "□", ink) {
                    state.snapTo(win, if (win.snap == "max") "" else "max")
                }
                Caption("✕", Color(0xFFE04B4B)) { state.close(win) }
            }
            Box(Modifier.fillMaxSize()) { AppContent(state, win.app) }
        }
        if (win.snap.isEmpty()) {
            Handle(state, win, -1, 0, Alignment.CenterStart)
            Handle(state, win, 1, 0, Alignment.CenterEnd)
            Handle(state, win, 0, -1, Alignment.TopCenter)
            Handle(state, win, 0, 1, Alignment.BottomCenter)
            Handle(state, win, -1, -1, Alignment.TopStart)
            Handle(state, win, 1, -1, Alignment.TopEnd)
            Handle(state, win, -1, 1, Alignment.BottomStart)
            Handle(state, win, 1, 1, Alignment.BottomEnd)
        }
    }
}

@Composable
private fun Caption(symbol: String, color: Color, action: () -> Unit) {
    val latest by rememberUpdatedState(action)
    Box(
        Modifier
            .width(46.dp)
            .fillMaxHeight()
            .pointerInput(Unit) { detectTapGestures(onTap = { latest() }) },
        contentAlignment = Alignment.Center
    ) { Text(symbol, color = color) }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.Handle(
    state: DesktopState, win: Win, sx: Int, sy: Int, align: Alignment
) {
    val length = 48.dp
    val thick = 12.dp
    val shape = when {
        sx != 0 && sy != 0 -> Modifier.size(16.dp)
        sx != 0 -> Modifier.size(thick, length)
        else -> Modifier.size(length, thick)
    }
    Box(
        Modifier
            .align(align)
            .then(shape)
            .pointerInput(win.id) {
                detectDragGestures(
                    onDragStart = {
                        val now = state.bounds("", win)
                        win.x = now.left
                        win.y = now.top
                    },
                    onDragEnd = { state.save() },
                    onDrag = { change, amount ->
                        change.consume()
                        val dx = amount.x.toDp().value
                        val dy = amount.y.toDp().value
                        if (sx > 0) win.w = (win.w + dx).coerceAtLeast(260f)
                        if (sy > 0) win.h = (win.h + dy).coerceAtLeast(180f)
                        if (sx < 0) {
                            val w = (win.w - dx).coerceAtLeast(260f)
                            win.x += win.w - w
                            win.w = w
                        }
                        if (sy < 0) {
                            val h = (win.h - dy).coerceAtLeast(180f)
                            win.y += win.h - h
                            win.h = h
                        }
                    }
                )
            }
    )
}
