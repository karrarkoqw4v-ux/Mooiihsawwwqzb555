package com.matjari.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.sin

/** موج ماء متحرك داخل الزر + فقاعات صاعدة (الأزرار المائية) */
@Composable
fun Modifier.waterFx(base: Color = C.P2): Modifier {
    val t = rememberInfiniteTransition(label = "water")
    val ph by t.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "ph")
    val ph2 by t.animateFloat((2 * PI).toFloat(), 0f, infiniteRepeatable(tween(6500, easing = LinearEasing)), label = "ph2")
    val bob by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse), label = "bob")
    val bub by t.animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "bub")
    return drawBehind { drawWater(base, ph, ph2, bob, bub) }
}

private fun DrawScope.drawWater(base: Color, ph: Float, ph2: Float, bob: Float, bub: Float) {
    val w = size.width; val h = size.height
    fun wave(level: Float, amp: Float, len: Float, phase: Float, color: Color) {
        val p = Path(); val y0 = h * level
        p.moveTo(0f, h); p.lineTo(0f, y0)
        var x = 0f
        while (x <= w + 8f) { p.lineTo(x, y0 + amp * sin(x / len * 2f * PI.toFloat() + phase)); x += 8f }
        p.lineTo(w, h); p.close()
        drawPath(p, color)
    }
    val lift = (bob - .5f) * h * .06f
    wave(.50f + lift / h, h * .07f, w * .55f, ph, base.copy(alpha = .62f))
    wave(.60f - lift / h, h * .06f, w * .40f, ph2, Color.White.copy(alpha = .14f))
    wave(.72f + lift / h, h * .05f, w * .70f, ph + 1.7f, lerp(base, Color.Black, .25f).copy(alpha = .30f))
    // فقاعات
    val xs = floatArrayOf(.18f, .46f, .74f); val rs = floatArrayOf(.045f, .03f, .05f)
    for (i in 0..2) {
        val f = (bub + i * .33f) % 1f
        drawCircle(Color.White.copy(alpha = (1f - f) * .55f), h * rs[i] * (.6f + f * .5f), Offset(w * xs[i] + sin((f * 6f + i).toDouble()).toFloat() * 4f, h * (1.0f - f * .95f)))
    }
}
