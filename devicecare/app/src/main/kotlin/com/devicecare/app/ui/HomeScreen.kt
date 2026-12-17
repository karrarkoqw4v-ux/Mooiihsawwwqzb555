package com.devicecare.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devicecare.app.core.Perm
import com.devicecare.app.engine.Fmt
import com.devicecare.app.engine.HealthScore
import com.devicecare.app.perf.Boost
import com.devicecare.app.perf.Snapshot
import kotlinx.coroutines.launch

enum class Screen { HOME, APPS, CLEAN, QUICK, TEMP, GAME, PERMS }

private fun Screen.sec(): Sec? = when (this) {
    Screen.APPS -> Sec.APPS
    Screen.CLEAN -> Sec.CLEAN
    Screen.QUICK -> Sec.QUICK
    Screen.TEMP -> Sec.TEMP
    Screen.GAME -> Sec.GAME
    else -> null
}

private val ORDER = listOf(Screen.APPS, Screen.CLEAN, Screen.QUICK, Screen.TEMP, Screen.GAME)

@Composable
fun HomeScreen(perms: PermState, snap: Snapshot, go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var boosting by remember { mutableStateOf(false) }
    var boostText by remember { mutableStateOf<String?>(null) }
    val health = HealthScore.compute(snap.ramFreePct, snap.storageFreePct, snap.tempC, snap.thermal)
    val ringColor = when {
        health.score >= 85 -> C.accent
        health.score >= 65 -> C.gold
        else -> C.danger
    }
    val granted = Perm.entries.count { perms.granted(it) }

    Backdrop(ringColor) {
        LazyColumn(Modifier.statusBarsPadding().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(C.accent, C.cyan))), contentAlignment = Alignment.Center) {
                        Glyph(Ic.SHIELD, Color(0xFF04120E), 26.dp, 2.2f)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("حارس الجهاز", color = C.text, fontSize = 24.sp, fontWeight = FontWeight.Black)
                        Text("فحص • تنظيف • تسريع • تركيز على اللعبة", color = C.dim, fontSize = 12.sp)
                    }
                }
            }
            item {
                val shape = RoundedCornerShape(28.dp)
                Column(
                    Modifier.fillMaxWidth().clip(shape)
                        .background(Brush.linearGradient(listOf(Color(0xFF12304A), Color(0xFF0C1A30))))
                        .border(1.dp, ringColor.copy(alpha = 0.35f), shape).padding(18.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ScoreRing(health.score, ringColor, 124.dp, "من 100")
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(health.label, color = C.text, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 26.sp)
                            Gap(4.dp)
                            if (health.tips.isEmpty()) Dim("ما فيه شي يحتاج انتباه الحين")
                            else health.tips.take(2).forEach { Dim("• $it") }
                        }
                    }
                    Gap(14.dp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Gauge(snap.ramFreePct / 100f, "${snap.ramFreePct}%", "رام فاضية", if (snap.ramFreePct < 12) C.danger else C.accent, 74.dp)
                        Gauge(snap.storageFreePct / 100f, "${snap.storageFreePct}%", "تخزين فاضي", if (snap.storageFreePct < 10) C.danger else C.cyan, 74.dp)
                        Gauge(
                            (snap.tempC / 60f), if (snap.tempC > 0) "${"%.0f".format(snap.tempC)}°" else "—", "الحرارة",
                            if (snap.tempC >= 41f) C.danger else if (snap.tempC >= 38f) C.warn else C.ok, 74.dp,
                        )
                    }
                    Gap(14.dp)
                    Primary(
                        if (boosting) "جاري التسريع…" else "سرّع الجهاز الآن",
                        Modifier.fillMaxWidth(), enabled = !boosting, color = ringColor,
                    ) {
                        boosting = true
                        scope.launch {
                            val r = Boost.killBackground(ctx)
                            boostText = "تم إيقاف خلفية ${r.signalled} تطبيق • رام متحررة ${Fmt.bytes(r.freed)}"
                            boosting = false
                        }
                    }
                    boostText?.let { Gap(8.dp); Text(it, color = C.ok, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }
            }
            item {
                val ok = granted == Perm.entries.size
                val shape = RoundedCornerShape(18.dp)
                Row(
                    Modifier.fillMaxWidth().clip(shape).background(C.card2.copy(alpha = 0.7f)).border(1.dp, (if (ok) C.ok else C.gold).copy(alpha = 0.3f), shape)
                        .clickable { go(Screen.PERMS) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background((if (ok) C.ok else C.gold).copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                        Glyph(if (ok) Ic.CHECK else Ic.LOCK, if (ok) C.ok else C.gold, 22.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("الصلاحيات: $granted من ${Perm.entries.size}", color = C.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Dim(if (ok) "كل الميزات شغّالة" else "اضغط لمنح الصلاحيات وتفعيل كل الميزات")
                    }
                    Glyph(Ic.CHEVRON, C.dim, 20.dp)
                }
            }
            item { Text("الأقسام", color = C.dim, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp)) }
            ORDER.forEachIndexed { i, s ->
                val sec = s.sec()!!
                item {
                    val shape = RoundedCornerShape(22.dp)
                    Row(
                        Modifier.fillMaxWidth().clip(shape)
                            .background(Brush.linearGradient(listOf(C.card2.copy(alpha = 0.95f), C.card)))
                            .border(1.dp, sec.a.copy(alpha = 0.22f), shape)
                            .clickable { go(s) }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(sec, 54.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(sec.title, color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            Gap(2.dp)
                            Dim(sec.short)
                        }
                        Text("${i + 1}", color = sec.a.copy(alpha = 0.55f), fontSize = 26.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            item { Spacer(Modifier.padding(bottom = 28.dp)) }
        }
    }
}
