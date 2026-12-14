package com.matjari.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private fun circ(cx: Float, cy: Float, r: Float) =
    "M${cx - r},$cy a$r,$r 0 1,0 ${2 * r},0 a$r,$r 0 1,0 ${-2 * r},0z"

private val PATHS: Map<String, String> = mapOf(
    "user" to circ(12f, 8f, 4f) + "M4 21c0-4 4-6 8-6s8 2 8 6",
    "cube" to "M12 3l8 4.5v9L12 21l-8-4.5v-9z M12 12l8-4.5M12 12v9M12 12L4 7.5",
    "layers" to "M12 3l9 5-9 5-9-5z M3 12.5l9 5 9-5M3 17l9 5 9-5",
    "game" to "M7 7h10a5.5 5.5 0 0 1 0 11H7A5.5 5.5 0 0 1 7 7z M7 10v5M4.5 12.5h5" + circ(16f, 11.5f, .8f) + circ(18f, 14f, .8f),
    "grid" to "M4 4h7v7H4z M13 4h7v7h-7z M4 13h7v7H4z M13 13h7v7h-7z",
    "more" to circ(5f, 12f, 1.2f) + circ(12f, 12f, 1.2f) + circ(19f, 12f, 1.2f),
    "home" to "M3 11l9-8 9 8v9a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z",
    "bell" to "M6 16V11a6 6 0 0 1 12 0v5l2 2H4z M10 21h4",
    "search" to circ(11f, 11f, 7f) + "M20 20l-4-4",
    "heart" to "M12 20s-8-5-8-11a4.5 4.5 0 0 1 8-2.5A4.5 4.5 0 0 1 20 9c0 6-8 11-8 11z",
    "backl" to "M19 12H5M11 6l-6 6 6 6",
    "plus" to "M12 5v14M5 12h14",
    "trash" to "M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13",
    "check" to "M5 12.5l4.5 4.5L19 7.5",
    "shield" to "M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z M9 12l2.2 2.2L15.5 10",
    "bolt" to "M13 2L4 14h7l-1 8 9-12h-7z",
    "store" to "M4 9l1.5-5h13L20 9 M4 9a2.7 2.7 0 0 0 5.3 0 2.7 2.7 0 0 0 5.4 0A2.7 2.7 0 0 0 20 9 M5 12v8h14v-8 M10 20v-5h4v5",
    "send" to "M21 3L3 11l7 3 3 7z M10 14l11-11",
    "image" to "M6 4h12a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z" + circ(9f, 10f, 1.6f) + "M4 18l5-5 4 4 3-3 5 5",
    "chat" to "M4 5h16v11H9l-5 4z",
    "cart" to "M3 4h3l2.5 11h10L21 8H7" + circ(9f, 20f, 1.3f) + circ(18f, 20f, 1.3f),
    "close" to "M6 6l12 12M18 6L6 18",
    "chev" to "M14 6l-6 6 6 6",
    "share" to "M12 3v12M7 8l5-5 5 5M5 14v6h14v-6",
    "bank" to "M3 9l9-5 9 5M5 10v8M10 10v8M14 10v8M19 10v8M3 20h18",
    "wallet" to "M6 6h12a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V9a3 3 0 0 1 3-3z M3 10h18M16 15h2",
    "card" to "M6 5h12a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3z M3 10h18M6 15h4",
    "filter" to "M4 7h10M18 7h2M4 17h2M10 17h10" + circ(16f, 7f, 2f) + circ(8f, 17f, 2f),
)

@Composable
fun Ico(name: String, tint: Color = C.Text, size: Dp = 22.dp, width: Float = 1.9f, modifier: Modifier = Modifier) {
    val path = PATHS.getValue(name).let { PathParser().parsePathString(it).toPath() }
    Canvas(modifier.size(size)) {
        val k = this.size.width / 24f
        scale(k, k, pivot = Offset.Zero) {
            drawPath(path, tint, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** ألوان واضحة لكل أيقونة */
fun iconColor(name: String): Color = when (name) {
    "user" -> Color(0xFF60A5FA); "game" -> Color(0xFFF472B6); "grid" -> Color(0xFF34D399); "layers" -> Color(0xFFFBBF24)
    "cube" -> Color(0xFFA78BFA); "store" -> Color(0xFFA78BFA); "bolt" -> Color(0xFFFBBF24); "shield" -> Color(0xFF34D399)
    "wallet" -> Color(0xFF10B981); "bank" -> Color(0xFF60A5FA); "card" -> Color(0xFFF472B6); "chat" -> Color(0xFF22D3EE)
    "image" -> Color(0xFF60A5FA); "bell" -> Color(0xFFFBBF24); "heart" -> Color(0xFFF87171); "cart" -> Color(0xFFA78BFA)
    "send" -> Color(0xFF60A5FA); "more" -> Color(0xFF94A3B8); "close" -> Color(0xFFEF4444); else -> Color(0xFFA78BFA)
}
