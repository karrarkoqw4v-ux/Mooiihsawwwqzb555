package com.devicecare.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Line icons drawn with paths (iOS-settings style: white glyph on a coloured squircle). Identical on every phone. */
enum class Ic { SHIELD, SPARKLE, BOLT, TRASH, GAMEPAD, BACK, CHEVRON, CHECK, LOCK, ROCKET, SNOW, GEAR, FIRE, BATTERY, BELL, SCREEN, NET, TEMP, FOLDER }

private fun path(block: Path.() -> Unit) = Path().apply(block)

@Composable
fun Glyph(ic: Ic, tint: Color, size: Dp = 24.dp, stroke: Float = 1.9f) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val line = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        withTransform({ scale(s, s, Offset.Zero) }) { draw(ic, tint, line) }
    }
}

private fun DrawScope.draw(ic: Ic, c: Color, line: Stroke) {
    when (ic) {
        Ic.SHIELD -> {
            drawPath(path {
                moveTo(12f, 2.8f); lineTo(19.5f, 5.8f); lineTo(19.5f, 11.5f)
                cubicTo(19.5f, 16f, 16.5f, 19.6f, 12f, 21.2f)
                cubicTo(7.5f, 19.6f, 4.5f, 16f, 4.5f, 11.5f); lineTo(4.5f, 5.8f); close()
            }, c, style = line)
            drawPath(path { moveTo(8.6f, 12.2f); lineTo(11f, 14.6f); lineTo(15.6f, 9.6f) }, c, style = line)
        }
        Ic.SPARKLE -> {
            drawPath(path {
                moveTo(10.5f, 3f); lineTo(12.6f, 9f); lineTo(18.5f, 11f); lineTo(12.6f, 13f)
                lineTo(10.5f, 19f); lineTo(8.4f, 13f); lineTo(2.5f, 11f); lineTo(8.4f, 9f); close()
            }, c, style = Fill)
            drawPath(path {
                moveTo(19f, 2.5f); lineTo(19.9f, 5f); lineTo(22.4f, 5.9f); lineTo(19.9f, 6.8f)
                lineTo(19f, 9.3f); lineTo(18.1f, 6.8f); lineTo(15.6f, 5.9f); lineTo(18.1f, 5f); close()
            }, c, style = Fill)
            drawPath(path {
                moveTo(18.5f, 15f); lineTo(19.2f, 17f); lineTo(21.2f, 17.7f); lineTo(19.2f, 18.4f)
                lineTo(18.5f, 20.4f); lineTo(17.8f, 18.4f); lineTo(15.8f, 17.7f); lineTo(17.8f, 17f); close()
            }, c, style = Fill)
        }
        Ic.BOLT -> drawPath(path {
            moveTo(13.8f, 1.8f); lineTo(5f, 13.2f); lineTo(11f, 13.2f); lineTo(9.8f, 22.2f)
            lineTo(19f, 10.2f); lineTo(12.8f, 10.2f); close()
        }, c, style = Fill)
        Ic.TRASH -> {
            drawPath(path { moveTo(4f, 7f); lineTo(20f, 7f) }, c, style = line)
            drawPath(path { moveTo(9f, 7f); lineTo(9f, 4.2f); lineTo(15f, 4.2f); lineTo(15f, 7f) }, c, style = line)
            drawPath(path { moveTo(6f, 7f); lineTo(7f, 20f); lineTo(17f, 20f); lineTo(18f, 7f) }, c, style = line)
            drawPath(path { moveTo(10f, 11f); lineTo(10f, 16f); moveTo(14f, 11f); lineTo(14f, 16f) }, c, style = line)
        }
        Ic.GAMEPAD -> {
            drawPath(path {
                moveTo(7f, 7.8f); lineTo(17f, 7.8f)
                cubicTo(19.6f, 7.8f, 21.2f, 10f, 21.7f, 13.2f); lineTo(22f, 15.8f)
                cubicTo(22.2f, 17.4f, 21.2f, 18.5f, 20f, 18.2f)
                cubicTo(19f, 18f, 18.4f, 17.2f, 17.4f, 16f); lineTo(6.6f, 16f)
                cubicTo(5.6f, 17.2f, 5f, 18f, 4f, 18.2f)
                cubicTo(2.8f, 18.5f, 1.8f, 17.4f, 2f, 15.8f); lineTo(2.3f, 13.2f)
                cubicTo(2.8f, 10f, 4.4f, 7.8f, 7f, 7.8f); close()
            }, c, style = line)
            drawPath(path { moveTo(8f, 10.6f); lineTo(8f, 14.2f); moveTo(6.2f, 12.4f); lineTo(9.8f, 12.4f) }, c, style = line)
            drawCircle(c, 1.1f, Offset(15.6f, 11.4f))
            drawCircle(c, 1.1f, Offset(17.9f, 13.4f))
        }
        Ic.BACK -> drawPath(path { moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }, c, style = line)
        Ic.CHEVRON -> drawPath(path { moveTo(15f, 5f); lineTo(8f, 12f); lineTo(15f, 19f) }, c, style = line)
        Ic.CHECK -> drawPath(path { moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f) }, c, style = line)
        Ic.LOCK -> {
            drawPath(path { moveTo(6f, 11f); lineTo(18f, 11f); lineTo(18f, 20f); lineTo(6f, 20f); close() }, c, style = line)
            drawPath(path { moveTo(8.5f, 11f); lineTo(8.5f, 8f); cubicTo(8.5f, 4.5f, 15.5f, 4.5f, 15.5f, 8f); lineTo(15.5f, 11f) }, c, style = line)
        }
        Ic.ROCKET -> {
            drawPath(path {
                moveTo(12f, 2.5f); cubicTo(16f, 5f, 17f, 10f, 15.5f, 15f); lineTo(8.5f, 15f)
                cubicTo(7f, 10f, 8f, 5f, 12f, 2.5f); close()
            }, c, style = line)
            drawCircle(c, 1.6f, Offset(12f, 9f))
            drawPath(path { moveTo(8.5f, 12.5f); lineTo(5.5f, 16f); lineTo(8.8f, 15.5f) }, c, style = line)
            drawPath(path { moveTo(15.5f, 12.5f); lineTo(18.5f, 16f); lineTo(15.2f, 15.5f) }, c, style = line)
            drawPath(path { moveTo(12f, 17f); lineTo(12f, 21.5f) }, c, style = line)
        }
        Ic.FOLDER -> {
            drawPath(path { moveTo(3f, 7f); lineTo(3f, 18f); lineTo(21f, 18f); lineTo(21f, 9f); lineTo(11f, 9f); lineTo(9f, 6f); lineTo(3f, 6f); close() }, c, style = line)
        }
        Ic.GEAR -> {
            drawCircle(c, 3f, Offset(12f, 12f), style = line)
            drawCircle(c, 6.2f, Offset(12f, 12f), style = line)
            for (k in 0 until 8) {
                val a = Math.toRadians(k * 45.0)
                val ca = Math.cos(a).toFloat(); val sa = Math.sin(a).toFloat()
                drawPath(path { moveTo(12f + ca * 6.2f, 12f + sa * 6.2f); lineTo(12f + ca * 9.4f, 12f + sa * 9.4f) }, c, style = line)
            }
        }
        Ic.SNOW -> for (k in 0 until 3) {
            val a = Math.toRadians(k * 60.0 + 90)
            val ca = Math.cos(a).toFloat(); val sa = Math.sin(a).toFloat()
            drawPath(path { moveTo(12f - ca * 9f, 12f - sa * 9f); lineTo(12f + ca * 9f, 12f + sa * 9f) }, c, style = line)
        }
        Ic.FIRE -> drawPath(path {
            moveTo(12f, 2.5f); cubicTo(13f, 6f, 18f, 8f, 18f, 14f); cubicTo(18f, 18f, 15.5f, 21.5f, 12f, 21.5f)
            cubicTo(8.5f, 21.5f, 6f, 18.5f, 6f, 15f); cubicTo(6f, 12.5f, 7.5f, 11f, 9f, 9.5f)
            cubicTo(9.5f, 11f, 10.5f, 11.5f, 11f, 11f); cubicTo(11.5f, 8f, 10.5f, 5f, 12f, 2.5f); close()
        }, c, style = line)
        Ic.BATTERY -> {
            drawPath(path { moveTo(3f, 8f); lineTo(19f, 8f); lineTo(19f, 16f); lineTo(3f, 16f); close() }, c, style = line)
            drawPath(path { moveTo(21f, 10.5f); lineTo(21f, 13.5f) }, c, style = line)
            drawPath(path { moveTo(5.5f, 10.5f); lineTo(12.5f, 10.5f); lineTo(12.5f, 13.5f); lineTo(5.5f, 13.5f); close() }, c, style = Fill)
        }
        Ic.BELL -> {
            drawPath(path {
                moveTo(5f, 17f); lineTo(19f, 17f); moveTo(6.5f, 17f); lineTo(6.5f, 11f)
                cubicTo(6.5f, 7.2f, 9f, 5f, 12f, 5f); cubicTo(15f, 5f, 17.5f, 7.2f, 17.5f, 11f); lineTo(17.5f, 17f)
                moveTo(12f, 5f); lineTo(12f, 3.5f); moveTo(10f, 19.5f); cubicTo(10.5f, 21f, 13.5f, 21f, 14f, 19.5f)
            }, c, style = line)
        }
        Ic.SCREEN -> {
            drawPath(path {
                moveTo(8f, 3f); lineTo(16f, 3f); cubicTo(17f, 3f, 18f, 4f, 18f, 5f); lineTo(18f, 19f)
                cubicTo(18f, 20f, 17f, 21f, 16f, 21f); lineTo(8f, 21f); cubicTo(7f, 21f, 6f, 20f, 6f, 19f)
                lineTo(6f, 5f); cubicTo(6f, 4f, 7f, 3f, 8f, 3f); close()
            }, c, style = line)
            drawPath(path { moveTo(10.5f, 18f); lineTo(13.5f, 18f) }, c, style = line)
        }
        Ic.NET -> {
            drawCircle(c, 9f, Offset(12f, 12f), style = line)
            drawPath(path { moveTo(12f, 3f); cubicTo(7.5f, 6f, 7.5f, 18f, 12f, 21f); moveTo(12f, 3f); cubicTo(16.5f, 6f, 16.5f, 18f, 12f, 21f); moveTo(3f, 12f); lineTo(21f, 12f) }, c, style = line)
        }
        Ic.TEMP -> {
            drawPath(path {
                moveTo(10f, 14f); lineTo(10f, 5f); cubicTo(10f, 3f, 14f, 3f, 14f, 5f); lineTo(14f, 14f)
                cubicTo(16f, 15f, 16.8f, 17f, 16f, 19f); cubicTo(15f, 21.5f, 9f, 21.5f, 8f, 19f); cubicTo(7.2f, 17f, 8f, 15f, 10f, 14f); close()
            }, c, style = line)
            drawCircle(c, 2f, Offset(12f, 17.5f))
            drawPath(path { moveTo(12f, 17.5f); lineTo(12f, 8f) }, c, style = line)
        }
    }
}
