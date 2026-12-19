package com.jusoor.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Ic(
    name: String,
    size: Dp = 22.dp,
    tint: Color = pal.t,
    filled: Boolean = false,
    sw: Float = 1.9f,
    modifier: Modifier = Modifier,
) {
    val real = if (name == "endcall") "phone" else name
    val paths = remember(real) { (IconData.paths[real] ?: emptyList()).map { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier.size(size)) {
        val sc = this.size.width / 24f
        scale(sc, sc, pivot = Offset.Zero) {
            val draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit = {
                paths.forEach {
                    if (filled || name == "endcall") drawPath(it, tint)
                    else drawPath(it, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            if (name == "endcall") rotate(135f, Offset(12f, 12f), draw) else draw()
        }
    }
}

private val gP = listOf(
    "M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z" to 0xFFEA4335,
    "M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z" to 0xFF4285F4,
    "M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z" to 0xFFFBBC05,
    "M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z" to 0xFF34A853,
)

@Composable
fun GoogleLogo(size: Dp = 22.dp) {
    val ps = remember { gP.map { PathParser().parsePathString(it.first).toPath() to Color(it.second) } }
    Canvas(Modifier.size(size)) {
        val sc = this.size.width / 48f
        scale(sc, sc, pivot = Offset.Zero) { ps.forEach { drawPath(it.first, it.second) } }
    }
}

@Composable
fun FacebookLogo(size: Dp = 22.dp) {
    val f = remember { PathParser().parsePathString("M33.3 30.9l1.1-6.9h-6.6v-4.5c0-1.9.9-3.7 3.9-3.7h3V10s-2.7-.5-5.3-.5c-5.4 0-8.9 3.3-8.9 9.2V24h-6v6.9h6V48h7.4V30.9z").toPath() }
    Canvas(Modifier.size(size)) {
        val sc = this.size.width / 48f
        scale(sc, sc, pivot = Offset.Zero) {
            drawCircle(Color(0xFF1877F2), 24f, Offset(24f, 24f))
            drawPath(f, Color.White)
        }
    }
}
