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
    "download" to "M12 3v12M7 10.5l5 5 5-5M5 20h14",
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
    "minus" to "M5 12h14",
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
    "gift" to "M3 9h18v4H3z M5 13v8h14v-8 M12 9v12 M12 9C9 9 8 5.5 10 4.5S13 6 12 9z M12 9c3 0 4-3.5 2-4.5S11 6 12 9z",
    "settings" to "M4 6h9M17 6h3M4 12h3M11 12h9M4 18h11M19 18h1" + circ(15f, 6f, 2f) + circ(9f, 12f, 2f) + circ(17f, 18f, 2f),
    "lock" to "M6 11h12v9H6z M8 11V8a4 4 0 0 1 8 0v3",
    "star" to "M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z",
    "phone" to "M7 3h10v18H7z M11 18h2",
    "mail" to "M3 6h18v12H3z M3 7l9 6 9-6",
    "eye" to "M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z" + circ(12f, 12f, 3f),
    "edit" to "M4 20h4L19 9l-4-4L4 16z M13 7l4 4",
    "users" to circ(9f, 8f, 3.5f) + "M2 20c0-3.5 3-5.5 7-5.5s7 2 7 5.5 M17 4.5a3.5 3.5 0 0 1 0 7 M19 15c2 .8 3 2.4 3 5",
    "chart" to "M4 4v16h16 M8 16v-4M12 16V8M16 16v-6",
    "money" to circ(12f, 12f, 9f) + "M12 7v10M9.5 9.5c0-1.2 1.2-2 2.5-2s2.5.8 2.5 2-1.2 1.8-2.5 2-2.5.8-2.5 2 1.2 2 2.5 2 2.5-.8 2.5-2",
    "globe" to circ(12f, 12f, 9f) + "M3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18",
    "qr" to "M4 4h6v6H4z M14 4h6v6h-6z M4 14h6v6H4z M14 14h2v2h-2z M18 14h2v6h-4M14 20h2",
    "up" to "M7 17L17 7M9 7h8v8",
    "down" to "M17 7L7 17M15 17H7V9",
    "megaphone" to "M4 10v4h3l8 5V5L7 10z M18 9a4 4 0 0 1 0 6",
    "list" to "M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01",
    "logout" to "M10 4H5v16h5 M15 8l4 4-4 4M19 12H9",
    "moon" to "M20 14A8 8 0 1 1 10 4a6.5 6.5 0 0 0 10 10z",
    "clock" to circ(12f, 12f, 9f) + "M12 7v5l3 2",
    "camera" to "M4 8h4l2-3h4l2 3h4v12H4z" + circ(12f, 13f, 3.5f),
    "refresh" to "M20 11a8 8 0 0 0-14-4L4 9 M4 4v5h5 M4 13a8 8 0 0 0 14 4l2-2 M20 20v-5h-5",
    "info" to circ(12f, 12f, 9f) + "M12 11v6M12 7.5v.01",
    "key" to circ(8f, 15f, 4f) + "M11 12l9-9 M17 6l3 3 M14 9l2 2",
    "tag" to "M3 12V4h8l10 10-8 8z" + circ(7.5f, 8.5f, 1.2f),
    "ban" to circ(12f, 12f, 9f) + "M5.5 5.5l13 13",
    "play" to "M7 4l13 8-13 8z",
)

@Composable
fun Ico(name: String, tint: Color = C.Text, size: Dp = 22.dp, width: Float = 2.5f, modifier: Modifier = Modifier) {
    val path = (PATHS[name] ?: PATHS.getValue("info")).let { PathParser().parsePathString(it).toPath() }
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
    "gift" -> Color(0xFFF472B6); "settings" -> Color(0xFF818CF8); "lock" -> Color(0xFFFBBF24); "star" -> Color(0xFFFBBF24); "phone" -> Color(0xFF34D399)
    "mail" -> Color(0xFF60A5FA); "eye" -> Color(0xFF22D3EE); "edit" -> Color(0xFF60A5FA); "users" -> Color(0xFF60A5FA); "chart" -> Color(0xFF34D399); "money" -> Color(0xFFFBBF24)
    "globe" -> Color(0xFF22D3EE); "qr" -> Color(0xFFA78BFA); "up" -> Color(0xFF34D399); "down" -> Color(0xFFF87171); "megaphone" -> Color(0xFFF472B6); "list" -> Color(0xFFA78BFA)
    "logout" -> Color(0xFFEF4444); "moon" -> Color(0xFFA78BFA); "clock" -> Color(0xFFFBBF24); "camera" -> Color(0xFF60A5FA); "refresh" -> Color(0xFF22D3EE); "info" -> Color(0xFF60A5FA)
    "key" -> Color(0xFFFBBF24); "tag" -> Color(0xFFF472B6); "ban" -> Color(0xFFEF4444); "play" -> Color(0xFF34D399)
    "send" -> Color(0xFF60A5FA); "more" -> Color(0xFF94A3B8); "close" -> Color(0xFFEF4444); else -> Color(0xFFA78BFA)
}
