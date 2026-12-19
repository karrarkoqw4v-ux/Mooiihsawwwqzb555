package com.tawasol.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** أيقونات خطية بنفس مجموعة التصاميم (خط 2، أطراف مدوّرة). */
object Ic {
    private fun line(vararg d: String): ImageVector = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
        d.forEach { addPath(PathParser().parsePathString(it).toNodes(), stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) }
    }.build()
    val Home: ImageVector by lazy { line("M3 11 L12 3 L21 11 V20 A2 2 0 0 1 19 22 H5 A2 2 0 0 1 3 20 Z") }
    val Search: ImageVector by lazy { line("M3 11 A8 8 0 1 0 19 11 A8 8 0 1 0 3 11 Z", "M21 21 L16.7 16.7") }
    val Mail: ImageVector by lazy { line("M5 4 H19 A3 3 0 0 1 22 7 V17 A3 3 0 0 1 19 20 H5 A3 3 0 0 1 2 17 V7 A3 3 0 0 1 5 4 Z", "M22 7 L12 13 L2 7") }
    val Bell: ImageVector by lazy { line("M18 8 A6 6 0 0 0 6 8 C6 15 3 17 3 17 H21 C21 17 18 15 18 8", "M13.7 21 A2 2 0 0 1 10.3 21") }
    val User: ImageVector by lazy { line("M8 8 A4 4 0 1 0 16 8 A4 4 0 1 0 8 8 Z", "M4 21 A8 8 0 0 1 20 21") }
    val Sliders: ImageVector by lazy { line("M4 7 H14 M18 7 H20 M4 17 H6 M10 17 H20", "M14 7 A2 2 0 1 0 18 7 A2 2 0 1 0 14 7 Z", "M6 17 A2 2 0 1 0 10 17 A2 2 0 1 0 6 17 Z") }
    val Share: ImageVector by lazy { line("M4 12 V20 A2 2 0 0 0 6 22 H18 A2 2 0 0 0 20 20 V12 M16 6 L12 2 L8 6 M12 2 V15") }
    val Grid: ImageVector by lazy { line("M4.5 3 H8.5 A1.5 1.5 0 0 1 10 4.5 V8.5 A1.5 1.5 0 0 1 8.5 10 H4.5 A1.5 1.5 0 0 1 3 8.5 V4.5 A1.5 1.5 0 0 1 4.5 3 Z", "M15.5 3 H19.5 A1.5 1.5 0 0 1 21 4.5 V8.5 A1.5 1.5 0 0 1 19.5 10 H15.5 A1.5 1.5 0 0 1 14 8.5 V4.5 A1.5 1.5 0 0 1 15.5 3 Z", "M4.5 14 H8.5 A1.5 1.5 0 0 1 10 15.5 V19.5 A1.5 1.5 0 0 1 8.5 21 H4.5 A1.5 1.5 0 0 1 3 19.5 V15.5 A1.5 1.5 0 0 1 4.5 14 Z", "M15.5 14 H19.5 A1.5 1.5 0 0 1 21 15.5 V19.5 A1.5 1.5 0 0 1 19.5 21 H15.5 A1.5 1.5 0 0 1 14 19.5 V15.5 A1.5 1.5 0 0 1 15.5 14 Z") }
    val Play: ImageVector by lazy { line("M7 3 H17 A4 4 0 0 1 21 7 V17 A4 4 0 0 1 17 21 H7 A4 4 0 0 1 3 17 V7 A4 4 0 0 1 7 3 Z", "M10 8.5 L15 12 L10 15.5 Z") }
    val Plus: ImageVector by lazy { line("M12 5 V19 M5 12 H19") }
    val Check: ImageVector by lazy { line("M20 6 L9 17 L4 12") }
    val Lock: ImageVector by lazy { line("M6 11 H18 A3 3 0 0 1 21 14 V19 A3 3 0 0 1 18 22 H6 A3 3 0 0 1 3 19 V14 A3 3 0 0 1 6 11 Z", "M7 11 V7 A5 5 0 0 1 17 7 V11") }
    val Edit: ImageVector by lazy { line("M12 20 H21 M16.5 3.5 A2.1 2.1 0 0 1 19.5 6.5 L7 19 L3 20 L4 16 Z") }
    val Camera: ImageVector by lazy { line("M23 19 A2 2 0 0 1 21 21 H3 A2 2 0 0 1 1 19 V8 A2 2 0 0 1 3 6 H7 L9 3 H15 L17 6 H21 A2 2 0 0 1 23 8 Z", "M8 13 A4 4 0 1 0 16 13 A4 4 0 1 0 8 13 Z") }
    val Clock: ImageVector by lazy { line("M3 12 A9 9 0 1 0 21 12 A9 9 0 1 0 3 12 Z", "M12 7 V12 L15 14") }
    val Trend: ImageVector by lazy { line("M22 7 L13.5 15.5 L8.5 10.5 L2 17 M16 7 H22 V13") }
    val Scan: ImageVector by lazy { line("M3 8 V5 A2 2 0 0 1 5 3 H8 M16 3 H19 A2 2 0 0 1 21 5 V8 M21 16 V19 A2 2 0 0 1 19 21 H16 M8 21 H5 A2 2 0 0 1 3 19 V16 M7 12 H17") }
    val Heart: ImageVector by lazy { line("M20.8 4.6 A5.5 5.5 0 0 0 13 4.6 L12 5.7 L11 4.6 A5.5 5.5 0 0 0 3.2 12.4 L4.2 13.5 L12 21 L19.8 13.5 L20.8 12.4 A5.5 5.5 0 0 0 20.8 4.6 Z") }
    val Chat: ImageVector by lazy { line("M21 11.5 A8.4 8.4 0 0 1 8.7 18.9 L3 21 L5 15.6 A8.4 8.4 0 1 1 21 11.5 Z") }
    val Save: ImageVector by lazy { line("M19 21 L12 16 L5 21 V5 A2 2 0 0 1 7 3 H17 A2 2 0 0 1 19 5 Z") }
    val Image: ImageVector by lazy { line("M6 3 H18 A3 3 0 0 1 21 6 V18 A3 3 0 0 1 18 21 H6 A3 3 0 0 1 3 18 V6 A3 3 0 0 1 6 3 Z", "M7.0 8.5 A1.5 1.5 0 1 0 10.0 8.5 A1.5 1.5 0 1 0 7.0 8.5 Z", "M21 15 L16 10 L5 21") }
}
