package com.devicecare.app.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box

/**
 * The app's icons are the phone's own system emoji, so they look native on every device and need no
 * icon assets. Arrows (back / chevron) are plain text glyphs that take the tint colour.
 */
enum class Ic(val emoji: String, val tinted: Boolean = false) {
    SHIELD("🛡️"), SPARKLE("🧹"), BOLT("⚡"), TRASH("🗑️"), GAMEPAD("🎮"),
    BACK("›", true), CHEVRON("‹", true), CHECK("✅"), LOCK("🔒"), ROCKET("🚀"),
    SNOW("❄️"), GEAR("⚙️"), FIRE("🔥"), BATTERY("🔋"), BELL("🔔"), SCREEN("📱"), NET("🌐"), TEMP("🌡️"),
}

@Composable
fun Glyph(ic: Ic, tint: Color, size: Dp = 24.dp, stroke: Float = 1.9f) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        val fs: TextUnit = (size.value * if (ic.tinted) 1.25f else 0.78f).sp
        Text(
            ic.emoji, fontSize = fs, color = if (ic.tinted) tint else Color.Unspecified, textAlign = TextAlign.Center,
            style = TextStyle(textDecoration = TextDecoration.None), maxLines = 1, softWrap = false,
        )
    }
}
