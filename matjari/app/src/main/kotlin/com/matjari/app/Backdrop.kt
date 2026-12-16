package com.matjari.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.sin

/** خلفيات متحركة ناعمة خلف كل الشاشات */
@Composable
fun Backdrop() {
    if (D.bg == 0) return
    val t by rememberInfiniteTransition(label = "bd").animateFloat(0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "t")
    val p = C.P; val p2 = C.P2; val soft = C.PSoft
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height; val ph = (t * 2 * PI).toFloat()
        when (D.bg) {
            1 -> { // أمواج مائية
                for (k in 0..2) {
                    val base = h * (.74f + k * .07f); val amp = 26f + k * 12f; val sp = (k + 1)
                    val path = Path().apply {
                        moveTo(0f, h); lineTo(0f, base)
                        var x = 0f; while (x <= w) { lineTo(x, base + amp * sin(x / w * 2f * PI.toFloat() * (1.2f + k * .4f) + ph * sp * (if (k % 2 == 0) 1 else -1))); x += 8f }
                        lineTo(w, h); close()
                    }
                    drawPath(path, Brush.verticalGradient(listOf((if (k == 1) p2 else p).copy(alpha = .22f - k * .04f), Color.Transparent), startY = base - amp, endY = h))
                }
            }
            2 -> { // شفق متحرك
                val cs = listOf(p, p2, soft)
                for (k in 0..2) {
                    val cx = w * (.25f + .5f * (.5f + .5f * sin(ph + k * 2.1f))); val cy = h * (.18f + .22f * k + .06f * sin(ph * 1.3f + k))
                    drawCircle(Brush.radialGradient(listOf(cs[k].copy(alpha = .28f), Color.Transparent), Offset(cx, cy), w * .65f), w * .65f, Offset(cx, cy))
                }
            }
            3 -> { // نقاط ضوئية
                val gap = 46f; var y = gap
                while (y < h) { var x = gap / 2; while (x < w) { val a = .06f + .1f * (.5f + .5f * sin(ph + x * .012f + y * .009f)); drawCircle(soft.copy(alpha = a), 2.2f, Offset(x, y)); x += gap }; y += gap }
            }
            4 -> { // أشعة قطرية
                for (k in 0..3) {
                    val x0 = w * (k * .33f - .1f) + 60f * sin(ph + k)
                    val path = Path().apply { moveTo(x0, 0f); lineTo(x0 + w * .22f, 0f); lineTo(x0 - w * .35f, h); lineTo(x0 - w * .57f, h); close() }
                    drawPath(path, Brush.verticalGradient(listOf(p.copy(alpha = .13f), Color.Transparent)))
                }
            }
            6 -> { // زجاج iOS: بقع ألوان ناعمة
                val dark = C.pal.dark
                val cs = listOf(Color(0xFF0A84FF), Color(0xFFBF5AF2), Color(0xFF30D158), Color(0xFF64D2FF))
                val pos = listOf(Offset(w * (.12f + .06f * sin(ph)), h * .08f), Offset(w * (.95f - .05f * sin(ph + 1f)), h * .42f), Offset(w * (.1f + .05f * sin(ph + 2f)), h * .86f), Offset(w * .85f, h * (.95f + .02f * sin(ph))))
                for (k in 0..3) drawCircle(Brush.radialGradient(listOf(cs[k].copy(alpha = if (dark) .42f else .22f), Color.Transparent), pos[k], w * .75f), w * .75f, pos[k])
            }
            5 -> { // فقاعات صاعدة
                for (k in 0 until 14) {
                    val s = (k * 0.137f) % 1f; val prog = (t + s) % 1f
                    val x = w * ((k * 0.211f + .07f) % 1f) + 18f * sin(ph * 2 + k); val y = h * (1.05f - prog * 1.15f)
                    val r = 6f + (k % 5) * 5f
                    drawCircle(soft.copy(alpha = .13f * (1f - prog * .6f)), r, Offset(x, y)); drawCircle(soft.copy(alpha = .3f * (1f - prog * .6f)), r, Offset(x, y), style = androidx.compose.ui.graphics.drawscope.Stroke(1.4f))
                }
            }
        }
    }
}
