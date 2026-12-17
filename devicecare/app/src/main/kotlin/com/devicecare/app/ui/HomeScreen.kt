package com.devicecare.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Environment
import android.os.StatFs
import com.devicecare.app.core.Perm
import com.devicecare.app.engine.Fmt
import com.devicecare.app.perf.Boost
import com.devicecare.app.perf.QuickScan

enum class Screen { HOME, APPS, CLEAN, QUICK, TEMP, GAME, PERMS }

private data class Entry(val screen: Screen, val emoji: String, val title: String, val sub: String, val color: Color)

private val ENTRIES = listOf(
    Entry(Screen.APPS, "🛡️", "فحص التطبيقات غير المرغوبة", "تطبيقات خطرة ومخفية وصلاحيات مشبوهة", C.danger),
    Entry(Screen.CLEAN, "🧹", "تنظيف وتسريع شامل", "ملفات مشبوهة ومكررة وكبيرة + تسريع الرام", C.accent),
    Entry(Screen.QUICK, "⚡", "فحص التقطيع والحرارة", "3–5 ثواني: مين يبطّئ جهازك ويسخّنه", C.warn),
    Entry(Screen.TEMP, "🗑️", "الملفات المؤقتة والمحذوفة", "سلة المحذوفات والمؤقتات والكاش", Color(0xFF6C8CFF)),
    Entry(Screen.GAME, "🎮", "وضع التركيز على اللعبة", "Hz و FPS ورسوم مناسبة + قطع الخلفية", C.gold),
)

@Composable
fun HomeScreen(perms: PermState, go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val mem = remember(perms.version) { Boost.memory(ctx) }
    val st = remember(perms.version) { StatFs(Environment.getDataDirectory().path) }
    val temp = remember(perms.version) { QuickScan.batteryTemp(ctx) }
    val granted = Perm.entries.count { perms.granted(it) }
    Box(Modifier.fillMaxSize().background(C.bg).statusBarsPadding()) {
        LazyColumn(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(Modifier.padding(top = 14.dp, bottom = 4.dp)) {
                    Text("حارس الجهاز", color = C.text, fontSize = 28.sp, fontWeight = FontWeight.Black)
                    Dim("فحص وتنظيف وتسريع وتركيز على اللعبة")
                }
            }
            item {
                Card {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Stat("الرام الفاضية", "${mem.freePct}%", if (mem.freePct < 12) C.danger else C.ok)
                        Stat("التخزين الفاضي", Fmt.bytes(st.availableBytes), if (st.availableBytes * 10 < st.totalBytes) C.danger else C.ok)
                        Stat("الحرارة", if (temp > 0) "${"%.1f".format(temp)}°" else "—", if (temp >= 41f) C.danger else C.ok)
                    }
                }
            }
            item {
                Card(color = C.card2, modifier = Modifier.clickable { go(Screen.PERMS) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("الصلاحيات: $granted من ${Perm.entries.size}", color = C.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Dim("اضغط لمنح الصلاحيات وتفعيل كل الميزات")
                        }
                        Chip(if (granted == Perm.entries.size) "كاملة" else "ناقصة", if (granted == Perm.entries.size) C.ok else C.gold)
                    }
                }
            }
            ENTRIES.forEachIndexed { i, e ->
                item {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.card).clickable { go(e.screen) }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(52.dp).clip(CircleShape).background(e.color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                            Text(e.emoji, fontSize = 24.sp)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${i + 1}. ${e.title}", color = C.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Dim(e.sub)
                        }
                        Text("‹", color = C.dim, fontSize = 26.sp)
                    }
                }
            }
            item { Spacer(Modifier.padding(bottom = 24.dp)) }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(label, color = C.dim, fontSize = 12.sp)
    }
}
