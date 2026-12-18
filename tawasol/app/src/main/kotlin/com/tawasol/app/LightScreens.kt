package com.tawasol.app

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LightBackground() {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFECE7DF), Color(0xFFD9D4CC), Color(0xFFB9B6B3)))))
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xF2FFFFFF), Color.Transparent), center = Offset(80f, 500f), radius = 1100f)))
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x8C7896D2), Color.Transparent), center = Offset(1200f, 1200f), radius = 900f)))
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xBFE6C8A0), Color.Transparent), center = Offset(0f, 2200f), radius = 1000f)))
}

@Composable
internal fun CodeBoxes(code: String) {
    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
        Row(Modifier.fillMaxWidth().padding(top = 26.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
            repeat(6) { i ->
                val active = i == code.length
                Box(
                    Modifier.size(50.dp, 62.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
                        .then(if (active) Modifier.border(2.dp, C.Blue, RoundedCornerShape(16.dp)) else Modifier),
                    contentAlignment = Alignment.Center
                ) { Text(code.getOrNull(i)?.toString() ?: "", fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, color = Color(0xFF111111)) }
            }
        }
    }
}

@Composable
internal fun Keypad(dark: Boolean, onDigit: (Char) -> Unit, onDelete: () -> Unit) {
    val letters = mapOf('2' to "ABC", '3' to "DEF", '4' to "GHI", '5' to "JKL", '6' to "MNO", '7' to "PQRS", '8' to "TUV", '9' to "WXYZ")
    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
        Column(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("123", "456", "789").forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { d -> Key(Modifier.weight(1f), d.toString(), letters[d], dark = dark) { onDigit(d) } }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(Modifier.weight(1f))
                Key(Modifier.weight(1f), "0", null, dark = dark) { onDigit('0') }
                Key(Modifier.weight(1f), "⌫", null, small = true, dark = dark) { onDelete() }
            }
        }
    }
}

@Composable
private fun Key(modifier: Modifier, label: String, sub: String?, small: Boolean = false, dark: Boolean, onClick: () -> Unit) {
    Column(modifier.pressable(onClick = onClick).height(50.dp).glass(RoundedCornerShape(12.dp), dark = dark), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(label, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = if (small) 20.sp else 24.sp, color = if (dark) Color.White else Color(0xFF111111))
        if (sub != null) Text(sub, fontSize = 9.sp, letterSpacing = 2.sp, color = if (dark) Color(0xFFBBBBBB) else Color(0xFF555555), modifier = Modifier.offset(y = (-2).dp))
    }
}

private data class Tab(val icon: ImageVector, val label: String)

@Composable
fun HomeScreen(user: User, onLogout: () -> Unit) {
    val tabs = listOf(Tab(Icons.Outlined.Home, "الرئيسية"), Tab(Icons.Outlined.Email, "الرسائل"), Tab(Icons.Outlined.Notifications, "الإشعارات"), Tab(Icons.Outlined.Person, "حسابي"))
    var selected by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current

    Box(Modifier.fillMaxSize()) {
        LightBackground()
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp).padding(top = 28.dp)) {
            Text(tabs[selected].label, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, color = Color(0xFF111111))
            when (selected) {
                0 -> Empty(tabs[0].icon, "لا توجد منشورات بعد", "تابع أشخاصاً ليظهر محتواهم هنا")
                1 -> Empty(tabs[1].icon, "لا توجد رسائل بعد", "ابدأ محادثة مع أحد أصدقائك")
                2 -> Empty(tabs[2].icon, "لا توجد إشعارات", "ستظهر هنا إشعاراتك الجديدة")
                else -> Column(Modifier.fillMaxWidth().padding(top = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(96.dp).clip(CircleShape).background(C.PrimaryBrush), contentAlignment = Alignment.Center) {
                        Text(user.username.take(1), color = Color.White, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 40.sp)
                    }
                    Text(user.username, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, modifier = Modifier.padding(top = 14.dp), color = Color(0xFF111111))
                    Text(user.email, fontFamily = Plex, fontSize = 16.sp, color = Color(0xFF555555), modifier = Modifier.padding(top = 4.dp))
                    Spacer(Modifier.height(30.dp))
                    Box(Modifier.pressable(onClick = onLogout).fillMaxWidth().height(56.dp).glass(RoundedCornerShape(28.dp), dark = false), contentAlignment = Alignment.Center) {
                        Text("تسجيل الخروج", color = C.Danger, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 17.sp)
                    }
                }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 18.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(64.dp).glass(RoundedCornerShape(32.dp), dark = false).padding(5.dp)) {
                val slot = maxWidth / tabs.size
                val x by animateDpAsState(slot * selected, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "ind")
                Box(Modifier.offset(x = x).width(slot).height(54.dp).clip(RoundedCornerShape(27.dp)).background(Color(0x240A6CF0)).border(1.dp, Color.White, RoundedCornerShape(27.dp)))
                Row(Modifier.fillMaxSize()) {
                    tabs.forEachIndexed { i, t ->
                        Box(Modifier.weight(1f).fillMaxHeight().pressable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); selected = i }, contentAlignment = Alignment.Center) {
                            Icon(t.icon, t.label, tint = if (i == selected) C.Blue else Color(0xFF555555), modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Empty(icon: ImageVector, title: String, sub: String) {
    Column(Modifier.fillMaxWidth().padding(top = 120.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Color(0xFF8A8A90), modifier = Modifier.size(44.dp))
        Text(title, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = Color(0xFF333333), modifier = Modifier.padding(top = 12.dp))
        Text(sub, fontFamily = Plex, fontSize = 15.sp, color = Color(0xFF777777), modifier = Modifier.padding(top = 4.dp))
    }
}
