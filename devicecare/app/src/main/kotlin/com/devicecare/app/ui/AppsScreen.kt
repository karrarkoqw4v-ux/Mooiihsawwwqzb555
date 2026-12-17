package com.devicecare.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.devicecare.app.apps.AppScanner
import com.devicecare.app.apps.ScannedApp
import com.devicecare.app.core.Perms
import com.devicecare.app.engine.Level
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class AppsViewModel(app: Application) : AndroidViewModel(app) {
    var scanning by mutableStateOf(false)
    var progress by mutableFloatStateOf(0f)
    var results by mutableStateOf<List<ScannedApp>?>(null)
    private var job: Job? = null

    fun scan() {
        if (scanning) return
        scanning = true
        progress = 0f
        job = viewModelScope.launch {
            val r = AppScanner.scan(getApplication()) { d, t -> progress = if (t == 0) 1f else d.toFloat() / t }
            results = r
            scanning = false
        }
    }
}

private fun Level.color(): Color = when (this) {
    Level.HIGH -> C.danger
    Level.MEDIUM -> C.warn
    Level.LOW -> C.gold
    Level.SAFE -> C.ok
}

private fun Level.title(): String = when (this) {
    Level.HIGH -> "خطر عالي"
    Level.MEDIUM -> "مشبوه"
    Level.LOW -> "انتبه"
    Level.SAFE -> "آمن"
}

/** Section 1: scan for unwanted / risky apps. */
@Composable
fun AppsScreen(onBack: () -> Unit) {
    val vm: AppsViewModel = viewModel()
    var showSafe by rememberSaveable { mutableStateOf(false) }
    Page(Sec.APPS.title, onBack, glow = Sec.APPS.a) {
        val res = vm.results
        val shown = res?.filter { showSafe || it.verdict.level != Level.SAFE }
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                SectionHero(
                    Sec.APPS,
                    "يقرا صلاحيات كل تطبيق ومصدر تثبيته وهل مفعّل له إمكانية وصول أو مسؤول جهاز أو قراءة إشعارات، ويعطي درجة خطر. هذا فحص سلوكي تقديري مو قاعدة فيروسات، فتطبيق موثوق ممكن يطلع «انتبه».",
                ) {
                    Gap(14.dp)
                    HeroButton(
                        if (vm.scanning) "جاري الفحص…" else if (res == null) "ابدأ الفحص" else "إعادة الفحص",
                        Sec.APPS.deepA, Modifier.fillMaxWidth(), enabled = !vm.scanning,
                    ) { vm.scan() }
                    if (vm.scanning) {
                        Gap(12.dp)
                        Bar(vm.progress, Color.White)
                    }
                }
            }
            if (res != null) {
                item {
                    Card {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Level.entries.forEach { l ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${res.count { it.verdict.level == l }}", color = l.color(), fontSize = 30.sp, fontWeight = FontWeight.Black)
                                    Text(l.title(), color = C.dim, fontSize = 12.sp)
                                }
                            }
                        }
                        Gap(10.dp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(showSafe, { showSafe = it })
                            Spacer(Modifier.width(10.dp))
                            Text("إظهار التطبيقات الآمنة", color = C.dim, fontSize = 13.sp)
                        }
                    }
                }
                items(shown ?: emptyList(), key = { it.facts.pkg }) { a -> AppRow(a) }
                if (shown.isNullOrEmpty()) item { Dim("ما لقيت تطبيقات مشبوهة. ممتاز.", Modifier.padding(8.dp)) }
            }
            item { Gap(24.dp) }
        }
    }
}

@Composable
private fun AppRow(a: ScannedApp) {
    val ctx = LocalContext.current
    val l = a.verdict.level
    Card(border = l.color().copy(alpha = if (l == Level.SAFE) 0.15f else 0.4f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(a.facts.pkg, 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(a.facts.label, color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1)
                Text(a.facts.pkg, color = C.dim, fontSize = 11.sp, maxLines = 1)
            }
            Chip(l.title() + " • " + a.verdict.score, l.color())
        }
        if (a.verdict.score > 0) {
            Gap(8.dp)
            Bar(a.verdict.score / 100f, l.color())
        }
        if (a.verdict.findings.isNotEmpty()) {
            Gap(8.dp)
            a.verdict.findings.forEach { Text("• " + it.text, color = C.text, fontSize = 13.sp, modifier = Modifier.padding(vertical = 1.dp)) }
        }
        Gap(4.dp)
        Dim("مثبّت قبل ${a.installedDaysAgo} يوم" + (a.facts.installer?.let { " • من $it" } ?: " • بدون متجر"))
        if (l != Level.SAFE) {
            Gap(10.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Ghost("معلومات") { ctx.startActivity(Perms.appDetailsIntent(a.facts.pkg)) }
                if (a.facts.accessibilityEnabled)
                    Ghost("إمكانية الوصول", color = C.warn) { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                if (!a.facts.isSystem)
                    Ghost("إزالة", color = C.danger) {
                        ctx.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${a.facts.pkg}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
            }
        }
    }
}
