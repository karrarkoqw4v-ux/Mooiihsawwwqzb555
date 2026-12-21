package com.jusoor.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shown once after a new account is created. */
@Composable
fun HelloScreen() {
    val tr = rememberInfiniteTransition(label = "hello")
    val shift by tr.animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Reverse), label = "s")
    val pulse by tr.animateFloat(1f, 1.05f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
    val sheen by tr.animateFloat(-0.4f, 1.4f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "sh")
    val cols = listOf(Color(0xFFFEDA77), Color(0xFFF58529), Color(0xFFDD2A7B), Color(0xFF8134AF), Color(0xFF515BD4))
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.linearGradient(cols, Offset(-400f + 900f * shift, 0f), Offset(900f + 900f * shift, 2400f)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(1f))
            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.logo_mark), null, Modifier.size(width = 150.dp, height = 135.dp))
            Spacer(Modifier.height(26.dp))
            T("مرحباً بك في Jusoor 🎉", 30.sp, 900, Color.White, lh = 1.4f, align = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            T("حسابك جاهز. شارك لحظاتك وتواصل مع الناس.", 16.sp, 500, Color(0xE6FFFFFF), lh = 1.5f, align = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.weight(1.2f))
            Box(Modifier.fillMaxWidth().graphicsLayer { scaleX = pulse; scaleY = pulse }.height(58.dp).clip(CircleShape).background(Color.White).pressScale({ Store.replace("interests") }, 0.95f), contentAlignment = Alignment.Center) {
                Box(Modifier.matchParentSize().background(Brush.horizontalGradient(0f to Color.Transparent, (sheen).coerceIn(0.01f, 0.98f) to Color(0x33DD2A7B), 1f to Color.Transparent)))
                T("دخول الآن", 19.sp, 800, Color(0xFFDD2A7B), lh = 1.2f)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
