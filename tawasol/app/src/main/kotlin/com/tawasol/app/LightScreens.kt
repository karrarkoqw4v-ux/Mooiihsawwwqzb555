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
import androidx.compose.material.icons.filled.Home as HomeF
import androidx.compose.material.icons.filled.Email as EmailF
import androidx.compose.material.icons.filled.Notifications as NotifF
import androidx.compose.material.icons.filled.Person as PersonF
import androidx.compose.material.icons.filled.Search as SearchF
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.RowScope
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

private data class Tab(val icon: ImageVector, val label: String, val active: ImageVector = icon)

@Composable
fun HomeScreen(user: User, onLogout: () -> Unit) {
    val tabs = listOf(Tab(Icons.Outlined.Home, "الرئيسية", Icons.Filled.HomeF), Tab(Icons.Outlined.Search, "بحث", Icons.Filled.SearchF), Tab(Icons.Outlined.Email, "الرسائل", Icons.Filled.EmailF), Tab(Icons.Outlined.Notifications, "الإشعارات", Icons.Filled.NotifF), Tab(Icons.Outlined.Person, "حسابي", Icons.Filled.PersonF))
    var selected by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current

    Box(Modifier.fillMaxSize()) {
        LightBackground()
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
            when (selected) {
                0 -> HomeTab(user) { selected = 3 }
                1 -> Page("بحث") {
                    SearchField("ابحث عن أشخاص")
                    Empty(Icons.Outlined.Search, "اكتب للبحث", "ستظهر هنا نتائج الأشخاص")
                }
                2 -> Page("الرسائل", action = Icons.Outlined.Edit) {
                    SearchField("بحث")
                    Empty(Icons.Outlined.Email, "لا توجد رسائل بعد", "ابدأ محادثة مع أحد أصدقائك")
                }
                3 -> Page("الإشعارات") { Empty(Icons.Outlined.Notifications, "لا توجد إشعارات", "ستظهر هنا إشعاراتك الجديدة") }
                else -> Page("حسابي") {
                    Column(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Avatar(user.username, 96, 40)
                        Text(user.username, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, modifier = Modifier.padding(top = 14.dp), color = Color(0xFF111111))
                        Text(user.email, fontFamily = Plex, fontSize = 16.sp, color = Color(0xFF555555), modifier = Modifier.padding(top = 4.dp))
                        Spacer(Modifier.height(30.dp))
                        Box(Modifier.pressable(onClick = onLogout).fillMaxWidth().height(56.dp).glass(RoundedCornerShape(28.dp), dark = false), contentAlignment = Alignment.Center) {
                            Text("تسجيل الخروج", color = C.Danger, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 17.sp)
                        }
                    }
                }
            }
        }
        // شريط سفلي عائم: التبويب النشط يتمدد بالاسم
        Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 18.dp)) {
            Row(Modifier.fillMaxWidth().height(66.dp).glassClear(RoundedCornerShape(33.dp)).padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEachIndexed { i, t ->
                    val on = i == selected
                    val w by animateFloatAsState(if (on) 2.3f else 1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow), label = "w")
                    Row(
                        Modifier.weight(w).fillMaxHeight()
                            .clip(RoundedCornerShape(27.dp)).then(if (on) Modifier.primaryFill(RoundedCornerShape(27.dp)) else Modifier)
                            .pressable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); selected = i },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(if (on) t.active else t.icon, t.label, tint = if (on) Color.White else Color(0xFF1C1C1E), modifier = Modifier.size(27.dp))
                        if (on) Text(t.label, color = Color.White, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 15.sp, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun Avatar(name: String, size: Int, font: Int) =
    Box(Modifier.size(size.dp).clip(CircleShape).background(C.PrimaryBrush), contentAlignment = Alignment.Center) {
        Text(name.take(1), color = Color.White, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = font.sp)
    }

@Composable
private fun HomeTab(user: User, openNotifs: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(user.username, 48, 20)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text("مرحباً", fontFamily = Plex, fontSize = 14.sp, color = Color(0xFF777777))
            Text(user.username, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = Color(0xFF111111))
        }
        Box(Modifier.size(44.dp).pressable { openNotifs() }.glass(CircleShape, dark = false), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Notifications, null, tint = Color(0xFF111111), modifier = Modifier.size(24.dp))
        }
    }
    // القصص: قصتك فقط (لا قصص وهمية)
    Row(Modifier.padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(68.dp).clip(CircleShape).border(2.dp, Color(0x55000000), CircleShape).padding(4.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Add, null, tint = C.Blue, modifier = Modifier.size(28.dp))
            }
            Text("قصتك", fontFamily = Plex, fontSize = 13.sp, color = Color(0xFF555555), modifier = Modifier.padding(top = 6.dp))
        }
    }
    Text("لك اليوم", fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = Color(0xFF111111), modifier = Modifier.padding(top = 22.dp))
    Empty(Icons.Outlined.Home, "لا توجد منشورات بعد", "تابع أشخاصاً ليظهر محتواهم هنا", top = 60)
}

@Composable
private fun ColumnScope.Page(title: String, action: ImageVector? = null, content: @Composable ColumnScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontFamily = Plex, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, color = Color(0xFF111111), modifier = Modifier.weight(1f))
        action?.let { Box(Modifier.size(44.dp).glass(CircleShape, dark = false), contentAlignment = Alignment.Center) { Icon(it, null, tint = Color(0xFF111111), modifier = Modifier.size(24.dp)) } }
    }
    Spacer(Modifier.height(14.dp))
    content()
}

@Composable
private fun SearchField(hint: String) {
    Row(Modifier.fillMaxWidth().height(48.dp).glass(RoundedCornerShape(24.dp), dark = false).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Search, null, tint = Color(0xFF8A8A90), modifier = Modifier.size(20.dp))
        Text(hint, fontFamily = Plex, fontSize = 16.sp, color = Color(0xFF8A8A90), modifier = Modifier.padding(start = 10.dp))
    }
}

@Composable
private fun Empty(icon: ImageVector, title: String, sub: String, top: Int = 100) {
    Column(Modifier.fillMaxWidth().padding(top = top.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Color(0xFF3A3A3C), modifier = Modifier.size(48.dp))
        Text(title, fontFamily = Plex, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = Color(0xFF333333), modifier = Modifier.padding(top = 12.dp))
        Text(sub, fontFamily = Plex, fontSize = 15.sp, color = Color(0xFF777777), modifier = Modifier.padding(top = 4.dp))
    }
}
