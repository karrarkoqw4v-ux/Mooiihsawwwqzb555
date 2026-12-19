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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.height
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
import com.devicecare.app.storage.Cleaner
import com.devicecare.app.storage.FileScanner
import com.devicecare.app.engine.JunkType
import com.devicecare.app.core.Perms
import com.devicecare.app.engine.Fmt
import com.devicecare.app.engine.HealthScore
import com.devicecare.app.perf.Boost
import com.devicecare.app.perf.Snapshot
import kotlinx.coroutines.launch

enum class Screen { HOME, APPS, CLEAN, QUICK, TEMP, GAME, FOCUS, SETTINGS, PERMS, FILES }

private fun Screen.sec(): Sec? = when (this) {
    Screen.APPS -> Sec.APPS
    Screen.CLEAN -> Sec.CLEAN
    Screen.QUICK -> Sec.QUICK
    Screen.TEMP -> Sec.TEMP
    Screen.GAME -> Sec.GAME
    Screen.FILES -> Sec.FILES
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
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val cfg = com.devicecare.app.game.FocusConfig(com.devicecare.app.core.Prefs(ctx))
        if (cfg.autoBoostOpen) Boost.killBackground(ctx)
        if (cfg.autoClean && Perms.granted(ctx, Perm.ALL_FILES)) {
            // Only thumbnail caches and logs: never photos, videos, documents or app/game data.
            val found = FileScanner.scan(setOf(JunkType.THUMBS, JunkType.LOG)).items
            if (found.isNotEmpty()) {
                val r = Cleaner.delete(ctx, found, false)
                boostText = "تنظيف تلقائي: انحذف ${r.deleted} ملف مؤقت • تحرر ${Fmt.bytes(r.freed)}"
            }
        }
    }

    Backdrop(ringColor) {
        LazyColumn(Modifier.statusBarsPadding().padding(horizontal = 16.dp), contentPadding = WindowInsets.navigationBars.asPaddingValues(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    IosBadge(Ic.SHIELD, C.accent, 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("حارس الجهاز", color = C.text, fontSize = 24.sp, fontWeight = FontWeight.Black)
                        Text("فحص • تنظيف • تسريع • تركيز على اللعبة", color = C.dim, fontSize = 12.sp, maxLines = 1)
                    }
                    Box(
                        Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.07f)).border(1.dp, C.line, CircleShape).clickable { go(Screen.SETTINGS) },
                        contentAlignment = Alignment.Center,
                    ) { Glyph(Ic.GEAR, C.text, 22.dp) }
                }
            }
            item {
                val shape = RoundedCornerShape(32.dp)
                Column(
                    Modifier.fillMaxWidth().clip(shape)
                        .background(Color.White.copy(alpha = 0.055f))
                        .drawBehind {
                            drawCircle(Brush.radialGradient(listOf(ringColor.copy(alpha = 0.30f), Color.Transparent), center = Offset(size.width * 0.85f, size.height * 0.1f), radius = size.width * 0.8f), radius = size.width * 0.8f, center = Offset(size.width * 0.85f, size.height * 0.1f))
                        }
                        .border(1.dp, Brush.linearGradient(listOf(ringColor.copy(alpha = 0.6f), Color.White.copy(alpha = 0.05f), ringColor.copy(alpha = 0.2f))), shape).padding(20.dp),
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Primary(
                            if (boosting) "جاري…" else "سرّع الآن",
                            Modifier.weight(1f), enabled = !boosting, color = ringColor,
                        ) {
                            boosting = true
                            scope.launch {
                                val r = Boost.killBackground(ctx)
                                boostText = "تم إيقاف خلفية ${r.signalled} تطبيق • رام متحررة ${Fmt.bytes(r.freed)}"
                                boosting = false
                            }
                        }
                        Primary(
                            if (boosting) "جاري…" else "برّد الجهاز",
                            Modifier.weight(1f), enabled = !boosting, color = C.cyan,
                        ) {
                            boosting = true
                            scope.launch {
                                val (r, t0, t1) = Boost.coolDown(ctx)
                                boostText = "أوقفت ${r.signalled} تطبيق يسخّن الجهاز • الحرارة ${"%.1f".format(t0)}° ← ${"%.1f".format(t1)}° (تنزل تدريجياً خلال دقائق)"
                                boosting = false
                            }
                        }
                    }
                    boostText?.let { Gap(8.dp); Text(it, color = C.ok, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }
            }
            item {
                val ok = granted == Perm.entries.size
                val shape = RoundedCornerShape(18.dp)
                Row(
                    Modifier.fillMaxWidth().clip(shape).background(Color.White.copy(alpha = 0.07f)).border(1.dp, (if (ok) C.ok else C.gold).copy(alpha = 0.35f), shape)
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
            val tiles = listOf(listOf(Screen.APPS, Screen.CLEAN), listOf(Screen.QUICK, Screen.TEMP), listOf(Screen.FILES))
            tiles.forEach { row ->
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { s -> Tile(s.sec()!!, Modifier.weight(1f)) { go(s) } }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            item { WideTile(Sec.GAME) { go(Screen.GAME) } }
            item { Spacer(Modifier.padding(bottom = 28.dp)) }
        }
    }
}

@Composable
private fun Tile(sec: Sec, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier.height(176.dp).clip(shape)
            .background(Color.White.copy(alpha = 0.055f))
            .drawBehind {
                drawCircle(Brush.radialGradient(listOf(sec.a.copy(alpha = 0.34f), Color.Transparent), center = Offset(size.width, 0f), radius = size.width * 0.9f), radius = size.width * 0.9f, center = Offset(size.width, 0f))
            }
            .border(1.dp, Brush.linearGradient(listOf(sec.a.copy(alpha = 0.5f), Color.White.copy(alpha = 0.05f))), shape)
            .clickable(onClick = onClick).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        IconBadge(sec, 50.dp)
        Column {
            Text(sec.title, color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, lineHeight = 21.sp, maxLines = 2)
            Gap(3.dp)
            Text(sec.short, color = C.dim, fontSize = 11.5.sp, lineHeight = 16.sp, maxLines = 2)
        }
    }
}

@Composable
private fun WideTile(sec: Sec, onClick: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(Color.White.copy(alpha = 0.055f))
            .drawBehind {
                drawCircle(Brush.radialGradient(listOf(sec.a.copy(alpha = 0.34f), Color.Transparent), center = Offset(size.width, size.height / 2), radius = size.width * 0.6f), radius = size.width * 0.6f, center = Offset(size.width, size.height / 2))
            }
            .border(1.dp, Brush.linearGradient(listOf(sec.a.copy(alpha = 0.5f), Color.White.copy(alpha = 0.05f))), shape)
            .clickable(onClick = onClick).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(sec, 58.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(sec.title, color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            Gap(3.dp)
            Text("اختار لعبتك، وخلّي النظام يركّز عليها بس", color = C.dim, fontSize = 12.5.sp)
        }
        Glyph(Ic.CHEVRON, C.dim, 22.dp)
    }
}
