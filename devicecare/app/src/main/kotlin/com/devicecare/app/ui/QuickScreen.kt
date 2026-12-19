package com.devicecare.app.ui

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.devicecare.app.core.Perm
import com.devicecare.app.core.Perms
import com.devicecare.app.engine.Fmt
import com.devicecare.app.engine.Suspect
import com.devicecare.app.perf.Boost
import com.devicecare.app.perf.QuickResult
import com.devicecare.app.perf.QuickScan
import kotlinx.coroutines.launch

class QuickViewModel(app: Application) : AndroidViewModel(app) {
    var running by mutableStateOf(false)
    var step by mutableIntStateOf(0)
    var stepLabel by mutableStateOf("")
    var result by mutableStateOf<QuickResult?>(null)
    var stopped by mutableStateOf<Set<String>>(emptySet())

    fun run() {
        if (running) return
        running = true
        step = 0
        stopped = emptySet()
        viewModelScope.launch {
            result = QuickScan.run(getApplication()) { s, label -> step = s; stepLabel = label }
            running = false
        }
    }

    fun stop(s: Suspect) {
        Boost.stopOne(getApplication(), s.activity.pkg)
        stopped = stopped + s.activity.pkg
    }
}

/** Section 3: the 3-5 second scan that names what causes lag and heat. */
@Composable
fun QuickScreen(perms: PermState, onBack: () -> Unit) {
    val vm: QuickViewModel = viewModel()
    val ctx = LocalContext.current
    Page(Sec.QUICK.title, onBack, glow = Sec.QUICK.a) {
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                SectionHero(
                    Sec.QUICK,
                    "يقيس الرام والتخزين والحرارة، ويحلل آخر 6 ساعات: مين شغّال بالخلفية، مين يسحب إنترنت، ومين كاشه ضخم. كل رقم يجي من استعلام حقيقي للنظام.",
                ) {
                    Gap(14.dp)
                    HeroButton(if (vm.running) "جاري الفحص…" else "افحص الآن", Sec.QUICK.deepA, Modifier.fillMaxWidth(), enabled = !vm.running) { vm.run() }
                }
            }
            item { NeedPerms(perms, listOf(Perm.USAGE)) }
            if (vm.running) {
                item { ScanRing(vm.step / 6f, "جاري الفحص", "${vm.step}/6 • ${vm.stepLabel}", C.gold) }
            }
            val r = vm.result
            if (r != null && !vm.running) {
                item {
                    Card {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            H("حالة الجهاز")
                            Chip("${"%.1f".format(r.tookMs / 1000f)} ثانية", C.gold)
                        }
                        Gap(12.dp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Gauge(r.mem.freePct / 100f, "${r.mem.freePct}%", "رام فاضية", if (r.mem.freePct < 12) C.danger else C.accent)
                            Gauge(r.storageFreePct / 100f, "${r.storageFreePct}%", "تخزين فاضي", if (r.storageFreePct < 10) C.danger else C.cyan)
                            Gauge(r.tempC / 60f, "${"%.0f".format(r.tempC)}°", "الحرارة", if (r.tempC >= 41f) C.danger else if (r.tempC >= 38f) C.warn else C.ok)
                        }
                        Gap(8.dp)
                        Labeled("الحالة الحرارية للنظام", thermalName(r.thermal), if (r.thermal >= 2) C.danger else C.ok)
                    }
                }
                if (r.notes.isNotEmpty()) item {
                    Card(color = C.card2, border = C.gold.copy(alpha = 0.35f)) {
                        r.notes.forEach { Text("• $it", color = C.gold, fontSize = 14.sp, modifier = Modifier.padding(vertical = 2.dp)) }
                    }
                }
                item { H("التطبيقات المشتبه بها", Modifier.padding(top = 4.dp)) }
                if (r.suspects.isEmpty()) item {
                    Dim(if (r.missing.isEmpty()) "ما لقيت تطبيق يسبب ضغط واضح بآخر 6 ساعات." else "فعّل الوصول لبيانات الاستخدام حتى يظهر التحليل.")
                }
                items(r.suspects, key = { it.activity.pkg }) { s ->
                    Card(border = C.warn.copy(alpha = 0.3f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(s.activity.pkg, 46.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.activity.label, color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1)
                                Dim("درجة الضغط ${s.score}")
                            }
                        }
                        Gap(8.dp)
                        Bar(s.score / 60f, C.warn)
                        Gap(8.dp)
                        s.reasons.forEach { Text("• $it", color = C.text, fontSize = 13.sp, modifier = Modifier.padding(vertical = 1.dp)) }
                        Gap(10.dp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (s.canStop) {
                                if (s.activity.pkg in vm.stopped) Chip("أُوقفت عملياته", C.ok)
                                else Ghost("أوقف الخلفية", color = C.accent) { vm.stop(s) }
                            }
                            Ghost("إيقاف إجباري") { ctx.startActivity(Perms.appDetailsIntent(s.activity.pkg)) }
                        }
                    }
                }
            }
            item { Gap(24.dp) }
        }
    }
}

private fun thermalName(s: Int) = when (s) {
    0 -> "طبيعي"
    1 -> "دافئ خفيف"
    2 -> "متوسط"
    3 -> "شديد"
    4 -> "حرج"
    else -> "خطر"
}
