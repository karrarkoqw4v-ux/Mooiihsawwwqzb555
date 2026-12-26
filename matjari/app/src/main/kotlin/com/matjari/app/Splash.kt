package com.matjari.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text

const val APP_NAME = "متجر سورس البيك"
val NAME_BRUSH = Brush.horizontalGradient(listOf(Color(0xFF64D2FF), Color(0xFF0A84FF), Color(0xFFBF5AF2), Color(0xFFFF375F)))

/** اسم التطبيق بتدرج ألوان */
@Composable
fun GradientName(size: Int, modifier: Modifier = Modifier) =
    Text(APP_NAME, modifier, style = TextStyle(brush = NAME_BRUSH, fontSize = size.sp, fontWeight = FontWeight.ExtraBold))

/** شاشة الدخول: حلقة متدرجة + الشعار بلا خلفية + اسم ملوّن + ثلاث نقاط */
@Composable
fun SplashScreen(hold: Boolean = false, onDone: () -> Unit) {
    val a = remember { Animatable(0f) }
    var fade by remember { mutableStateOf(1f) }
    LaunchedEffect(Unit) {
        a.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        if (!hold) { kotlinx.coroutines.delay(1100); animate(1f, 0f, animationSpec = tween(350)) { v, _ -> fade = v }; onDone() }
    }
    val t = rememberInfiniteTransition(label = "sp")
    val rot by t.animateFloat(0f, 360f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "rot")
    val dot by t.animateFloat(0f, 3f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "dot")
    Box(Modifier.fillMaxSize().alpha(fade).background(Color(0xFF05050C)), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Brush.radialGradient(listOf(Color(0xFF0A84FF).copy(alpha = .45f), Color.Transparent), Offset(0f, size.height * .45f), size.width * .8f), size.width, Offset(0f, size.height * .45f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFF375F).copy(alpha = .40f), Color.Transparent), Offset(size.width, size.height * .85f), size.width * .8f), size.width, Offset(size.width, size.height * .85f))
        }
        Column(Modifier.scale(.85f + .15f * a.value).alpha(a.value), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(190.dp), Alignment.Center) {
                Canvas(Modifier.fillMaxSize().rotate(rot)) {
                    drawCircle(Brush.sweepGradient(listOf(Color(0x0064D2FF), Color(0xFF64D2FF), Color(0xFFBF5AF2), Color(0xFFFF375F), Color(0x0064D2FF))), radius = size.minDimension / 2 - 6.dp.toPx(), style = Stroke(6.dp.toPx()))
                }
                Box(Modifier.size(176.dp).clip(CircleShape).background(Color(0xFF07070F)), Alignment.Center) { AppLogo(104.dp) }
            }
            Spacer(Modifier.height(30.dp))
            GradientName(36)
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(Color(0xFF64D2FF), Color(0xFFBF5AF2), Color(0xFFFF375F)).forEachIndexed { i, c ->
                    val on = (dot.toInt() % 3) == i
                    Box(Modifier.size(if (on) 12.dp else 9.dp).clip(CircleShape).background(c.copy(alpha = if (on) 1f else .55f)))
                }
            }
        }
    }
}
