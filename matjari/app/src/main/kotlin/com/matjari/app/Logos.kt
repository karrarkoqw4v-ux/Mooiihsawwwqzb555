package com.matjari.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Text
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** شعار التطبيق: حقيبة بإطار بنفسجي متوهج وعربة تسوق بيضاء */
@Composable
fun AppLogo(size: Dp) {
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 120f
        scale(k, k, pivot = Offset.Zero) {
            val grad = Brush.linearGradient(listOf(Color(0xFFC9B5FF), Color(0xFF8A62FF), Color(0xFF4F35E8)), Offset.Zero, Offset(120f, 120f))
            val fill = Brush.linearGradient(listOf(Color(0x8C8A62FF), Color(0x592A1A8A)), Offset.Zero, Offset(120f, 120f))
            val handle = Path().apply {
                moveTo(40f, 44f); lineTo(40f, 34f)
                arcTo(androidx.compose.ui.geometry.Rect(40f, 14f, 80f, 54f), 180f, 180f, false)
                lineTo(80f, 44f)
            }
            drawPath(handle, grad, style = Stroke(7f, cap = StrokeCap.Round))
            drawRoundRect(fill, Offset(14f, 42f), Size(92f, 68f), CornerRadius(18f))
            drawRoundRect(grad, Offset(14f, 42f), Size(92f, 68f), CornerRadius(18f), style = Stroke(6f))
            val cart = Path().apply {
                moveTo(34f, 62f); lineTo(43f, 62f); lineTo(50f, 86f); lineTo(80f, 86f); lineTo(87f, 67f); lineTo(48f, 67f)
            }
            drawPath(cart, Color.White, style = Stroke(5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(Color.White, 4.5f, Offset(55f, 96f))
            drawCircle(Color.White, 4.5f, Offset(77f, 96f))
        }
    }
}

/** حقيبة ثلاثية الأبعاد للبنر */
@Composable
fun Bag3D(modifier: Modifier = Modifier) {
    Canvas(modifier.size(150.dp, 120.dp)) {
        val k = this.size.width / 150f
        scale(k, k, pivot = Offset.Zero) {
            drawOval(Color(0xFF9D7BFF).copy(alpha = .8f), Offset(7f, 86f), Size(136f, 28f), style = Stroke(2f))
            drawOval(Color(0xFF5B36E8).copy(alpha = .5f), Offset(25f, 91f), Size(100f, 18f))
            val body = Path().apply { moveTo(52f, 40f); lineTo(44f, 96f); lineTo(106f, 96f); lineTo(98f, 40f); close() }
            drawPath(body, Brush.linearGradient(listOf(Color(0xFFB59BFF), Color(0xFF5B36E8)), Offset(44f, 40f), Offset(106f, 96f)))
            val shine = Path().apply { moveTo(52f, 40f); lineTo(44f, 96f); lineTo(66f, 96f); lineTo(74f, 40f); close() }
            drawPath(shine, Color.White.copy(alpha = .18f))
            val h = Path().apply {
                moveTo(62f, 44f); lineTo(62f, 28f)
                arcTo(androidx.compose.ui.geometry.Rect(62f, 14f, 90f, 42f), 180f, 180f, false)
                lineTo(90f, 44f)
            }
            drawPath(h, Color(0xFFC4ADFF), style = Stroke(4f, cap = StrokeCap.Round))
        }
    }
}

@Composable
private fun Tile(bg: Brush, size: Dp, radius: Dp, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.size(size).clip(RoundedCornerShape(radius)).background(bg), Alignment.Center, content = content)
}

private fun solid(c: Color) = Brush.linearGradient(listOf(c, c))

/** شعار منتج. fill=true يملأ المساحة المتاحة (بطاقات الإعلانات). */
@Composable
fun Logo(key: String, size: Dp, fill: Boolean = false, modifier: Modifier = Modifier) {
    val m = if (fill) modifier.fillMaxSize() else modifier.size(size).clip(RoundedCornerShape(size * .22f))
    val unit = if (fill) 84.dp else size
    Box(m.background(logoBg(key)), Alignment.Center) {
        if (key.startsWith("c:")) Text(key.removePrefix("c:"), color = Color.White, fontSize = (unit.value * .45f).sp, fontWeight = FontWeight.Bold)
        else when (key) {
            "netflix" -> Text("N", color = Color(0xFFE50914), fontSize = (unit.value * .8f).sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.SansSerif)
            "insta" -> Canvas(Modifier.size(unit * .55f)) {
                val w = this.size.width / 24f * 2f
                drawRoundRect(Color.White, Offset(3 * w / 2, 3 * w / 2), Size(this.size.width - 3 * w, this.size.width - 3 * w), CornerRadius(this.size.width * .28f), style = Stroke(w))
                drawCircle(Color.White, this.size.width * .18f, center, style = Stroke(w))
                drawCircle(Color.White, w * .5f, Offset(this.size.width * .72f, this.size.width * .28f))
            }
            "pubg" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.size(unit * .5f)) {
                    val w = this.size.width
                    drawArc(Color(0xFF6C7280), 180f, 180f, true, Offset(w * .08f, w * .12f), Size(w * .84f, w * .84f))
                    drawRect(Color(0xFF3A3F4B), Offset(w * .08f, w * .52f), Size(w * .84f, w * .12f))
                    drawRoundRect(Color(0xFF15171C), Offset(w * .28f, w * .42f), Size(w * .44f, w * .1f), CornerRadius(8f))
                }
                Text("PUBG MOBILE", color = Color(0xFFF5B82E), fontSize = (unit.value * .1f).sp, fontWeight = FontWeight.Black)
            }
            "ps" -> Box(
                Modifier.border2(Color(0xFF31A8FF), (unit.value * .04f).dp, (unit.value * .1f).dp).padding(horizontal = (unit.value * .08f).dp),
            ) { Text("Ps", color = Color(0xFF31A8FF), fontSize = (unit.value * .4f).sp, fontWeight = FontWeight.Bold) }
            "win" -> Canvas(Modifier.size(unit * .5f)) {
                val w = this.size.width; val g = w * .05f; val c = Color(0xFF2AA4FF)
                drawRect(c, Offset(0f, 0f), Size(w / 2 - g, w / 2 - g)); drawRect(c, Offset(w / 2 + g, 0f), Size(w / 2 - g, w / 2 - g))
                drawRect(c, Offset(0f, w / 2 + g), Size(w / 2 - g, w / 2 - g)); drawRect(c, Offset(w / 2 + g, w / 2 + g), Size(w / 2 - g, w / 2 - g))
            }
            "discord" -> Box(Modifier.size(unit * .62f).clip(CircleShape).background(Color(0xFF5865F2)), Alignment.Center) {
                Canvas(Modifier.size(unit * .36f)) {
                    val w = this.size.width
                    drawRoundRect(Color.White, Offset(0f, w * .1f), Size(w, w * .7f), CornerRadius(w * .3f))
                    drawCircle(Color(0xFF5865F2), w * .09f, Offset(w * .32f, w * .45f)); drawCircle(Color(0xFF5865F2), w * .09f, Offset(w * .68f, w * .45f))
                }
            }
            "gplay" -> Canvas(Modifier.size(unit * .5f)) {
                val w = this.size.width
                fun tri(c: Color, vararg p: Float) { drawPath(Path().apply { moveTo(p[0] * w, p[1] * w); lineTo(p[2] * w, p[3] * w); lineTo(p[4] * w, p[5] * w); close() }, c) }
                tri(Color(0xFF00D2FF), .1f, .05f, .6f, .5f, .1f, .95f)
                tri(Color(0xFF00F076), .1f, .05f, .85f, .38f, .6f, .5f)
                tri(Color(0xFFFF3A44), .1f, .95f, .85f, .62f, .6f, .5f)
                tri(Color(0xFFFFD400), .85f, .38f, .98f, .5f, .85f, .62f)
            }
            "gpt" -> Canvas(Modifier.size(unit * .55f)) {
                val w = this.size.width
                for (i in 0 until 3) {
                    val a = Path().apply { moveTo(w * .5f, w * .12f); lineTo(w * .85f, w * .32f); lineTo(w * .85f, w * .68f) }
                    drawContext.canvas.save(); drawContext.canvas.rotate(i * 120f, w / 2, w / 2)
                    drawPath(a, Color.White, style = Stroke(w * .08f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawContext.canvas.restore()
                }
            }
            "gonly" -> {}
            "canva" -> Text("Canva", color = Color.White, fontSize = (unit.value * .3f).sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, textAlign = TextAlign.Center)
        }
    }
}

private fun Modifier.border2(c: Color, w: Dp, r: Dp) = this.then(Modifier.border(w, c, RoundedCornerShape(r)))

private fun logoBg(k: String): Brush = when (k) {
    "netflix" -> solid(Color(0xFF0A0A0A))
    "insta" -> Brush.linearGradient(listOf(Color(0xFFFDC468), Color(0xFFF5365C), Color(0xFFA42FC2), Color(0xFF4F5BD5)), Offset(0f, 400f), Offset(400f, 0f))
    "pubg" -> Brush.radialGradient(listOf(Color(0xFF8A7A55), Color(0xFF2B2F3A)))
    "ps" -> solid(Color(0xFF001E36))
    "win" -> solid(Color(0xFF0B1A33))
    "discord" -> solid(Color(0xFF0B0A22))
    "gplay" -> solid(Color(0xFF0F1F2B))
    "gpt" -> solid(Color(0xFF10A37F))
    "canva" -> Brush.linearGradient(listOf(Color(0xFF00C4CC), Color(0xFF7D2AE8)))
    else -> Brush.linearGradient(listOf(Color(0xFF8A5CFF), Color(0xFF4F35E8)))
}
