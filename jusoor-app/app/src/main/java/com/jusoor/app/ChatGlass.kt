package com.jusoor.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

val GlassFill = Brush.verticalGradient(listOf(Color(0x40FFFFFF), Color(0x12FFFFFF)))
val GlassEdge = Brush.verticalGradient(listOf(Color(0x99FFFFFF), Color(0x1AFFFFFF)))

/** زجاج مائي: تعبئة شفافة + حد لامع */
fun Modifier.glass(shape: Shape = CircleShape): Modifier =
    this.clip(shape).background(Color(0x33141A24)).background(GlassFill).border(1.dp, GlassEdge, shape)

/** خلفية المحادثة من تصميم المستخدم */
@Composable
fun ChatDoodleBg(modifier: Modifier = Modifier) {
    Box(modifier.background(Color(0xFF0E1824))) {
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.jusoor.app.R.drawable.chat_bg), null, Modifier.fillMaxSize(), alpha = 0.55f, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x80B0306A), Color.Transparent), center = Offset(1100f, 150f), radius = 900f)))
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x907A3FD0), Color.Transparent), center = Offset(0f, 2300f), radius = 1100f)))
    }
}
