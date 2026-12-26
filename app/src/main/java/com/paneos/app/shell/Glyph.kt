package com.paneos.app.shell

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** Original PaneOS icons, drawn on a 48-unit grid. */
@Composable
fun Glyph(name: String, units: Int) {
    Canvas(Modifier.size(units.dp)) {
        val k = size.width / 48f
        val blue = Color(0xFF2A9DF4)
        val gold = Color(0xFFF2B93B)
        when (name) {
            "This PC" -> {
                block(k, 4f, 8f, 40f, 27f, blue)
                block(k, 8f, 12f, 32f, 19f, Color(0xFFBFE3FF))
                block(k, 20f, 35f, 8f, 6f, Color(0xFF8A9BAA))
                block(k, 13f, 40f, 22f, 4f, Color(0xFF8A9BAA))
            }
            "Recycle Bin" -> {
                block(k, 9f, 9f, 30f, 6f, Color(0xFFB8C7D4))
                block(k, 12f, 16f, 24f, 28f, Color(0xFFE5EEF5))
                block(k, 19f, 22f, 3f, 16f, blue)
                block(k, 27f, 22f, 3f, 16f, blue)
            }
            "User folder" -> {
                block(k, 4f, 9f, 18f, 10f, Color(0xFFD99A20))
                block(k, 4f, 14f, 40f, 27f, gold)
                block(k, 4f, 20f, 40f, 21f, Color(0xFFFFD36B))
            }
            "Start" -> {
                block(k, 6f, 6f, 36f, 36f, blue)
                block(k, 13f, 17f, 22f, 18f, Color.White)
            }
            "Search" -> {
                drawCircle(blue, 13f * k, Offset(21f * k, 21f * k), style = Stroke(5f * k))
                drawLine(blue, Offset(30f * k, 30f * k), Offset(41f * k, 41f * k), 5f * k)
            }
            else -> {
                block(k, 5f, 10f, 26f, 26f, Color(0xFF8A9BAA))
                block(k, 17f, 16f, 26f, 26f, blue)
            }
        }
    }
}

private fun DrawScope.block(k: Float, x: Float, y: Float, w: Float, h: Float, color: Color) {
    drawRoundRect(color, Offset(x * k, y * k), Size(w * k, h * k), CornerRadius(3f * k))
}
