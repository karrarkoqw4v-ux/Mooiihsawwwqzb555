package com.jusoor.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

val PBG_COLORS = listOf("none" to Color.Transparent, "red" to Color(0xFFEF4444), "pink" to Color(0xFFEC4899), "orange" to Color(0xFFF97316), "yellow" to Color(0xFFEAB308),
    "green" to Color(0xFF22C55E), "teal" to Color(0xFF14B8A6), "blue" to Color(0xFF3B82F6), "purple" to Color(0xFF8B5CF6), "gray" to Color(0xFF6B7280))

fun pbgBrush(key: String): Brush? { val c = PBG_COLORS.firstOrNull { it.first == key }?.second ?: return null; if (key == "none" || key.isEmpty()) return null; return Brush.verticalGradient(listOf(c.copy(alpha = 0.6f), c.copy(alpha = 0.22f), Color.Transparent)) }

@Composable
fun PbgPicker() {
    val a = Store.m()
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        T("لون خلفية الملف الشخصي", 14.sp, 700, modifier = Modifier.padding(bottom = 8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PBG_COLORS.forEach { (k, c) ->
                val on = (a.extra["pbg"] ?: "none") == k
                Box(Modifier.size(38.dp).clip(CircleShape).background(if (k == "none") pal.s2 else c).border(if (on) 3.dp else 1.dp, if (on) Color.White else pal.line, CircleShape)
                    .tap { a.extra["pbg"] = k; Store.save(); Store.scope.launch { Cloud.setPbg(k) } }, contentAlignment = Alignment.Center) { if (k == "none") T("✕", 14.sp, 700, pal.m, tr = false) }
            }
        }
    }
}
