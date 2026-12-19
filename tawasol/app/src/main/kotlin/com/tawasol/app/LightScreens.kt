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

