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
 * The app's icons are plain single-colour symbols from the phone's own system fonts (no multi-colour emoji). Arrows (back / chevron) are plain text glyphs that take the tint colour.
 */
enum class Ic(val emoji: String, val tinted: Boolean = false) {
    SHIELD("⚠"), SPARKLE("♻"), BOLT("⚡"), TRASH("⌫"), GAMEPAD("⚔"),
    BACK("›", true), CHEVRON("‹", true), CHECK("✔"), LOCK("⚿"), ROCKET("➤"),
    SNOW("❄"), GEAR("⚙"), FIRE("♨"), BATTERY("▰"), BELL("☏"), SCREEN("▭"), NET("⇅"), TEMP("♨"),
}

/**
 * Asks the system for the plain (text-style, single-colour) form of each emoji by adding U+FE0E,
 * so icons take the app's colours instead of the multi-colour emoji look. Phones whose font has
 * no text form for a symbol show their normal system emoji instead.
 */
fun String.mono(): String {
    val sb = StringBuilder()
    var i = 0
    while (i < length) {
        val cp = codePointAt(i)
        i += Character.charCount(cp)
        if (cp == 0xFE0F || cp == 0xFE0E) continue
        sb.appendCodePoint(cp)
        val emoji = cp in setOf(0x26A1, 0x2699, 0x2705, 0x2716, 0x26A0, 0x2744, 0x2714, 0x267B, 0x2694, 0x2668, 0x260F, 0x26BF)
        if (emoji) sb.append('\uFE0E')
    }
    return sb.toString()
}

@Composable
fun Glyph(ic: Ic, tint: Color, size: Dp = 24.dp, stroke: Float = 1.9f) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        val fs: TextUnit = (size.value * if (ic.tinted) 1.25f else 0.78f).sp
        Text(
            ic.emoji.mono(), fontSize = fs, color = tint, textAlign = TextAlign.Center,
            style = TextStyle(textDecoration = TextDecoration.None), maxLines = 1, softWrap = false,
        )
    }
}
