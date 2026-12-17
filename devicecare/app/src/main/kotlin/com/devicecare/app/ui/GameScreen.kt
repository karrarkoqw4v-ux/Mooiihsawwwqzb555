package com.devicecare.app.ui

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.devicecare.app.core.Perm
import com.devicecare.app.core.Prefs
import com.devicecare.app.engine.DeviceProfile
import com.devicecare.app.engine.Fmt
import com.devicecare.app.engine.GamePlanner
import com.devicecare.app.engine.Recommendation
import com.devicecare.app.game.BoostState
import com.devicecare.app.game.DeviceProbe
import com.devicecare.app.game.GameApp
import com.devicecare.app.game.GameBoostService
import com.devicecare.app.game.GameRepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GameViewModel(app: Application) : AndroidViewModel(app) {
    val prefs = Prefs(app)
    var games by mutableStateOf<List<GameApp>>(emptyList())
    var others by mutableStateOf<List<GameApp>>(emptyList())
    var selected by mutableStateOf(prefs.selectedGame)
    var profile by mutableStateOf<DeviceProfile?>(null)
    var rec by mutableStateOf<Recommendation?>(null)

    var kill by mutableStateOf(prefs.killBackground)
    var net by mutableStateOf(prefs.blockNetwork)
    var gms by mutableStateOf(prefs.keepGoogleServices)
    var dnd by mutableStateOf(prefs.silenceNotifications)
    var hz by mutableStateOf(prefs.forceRefresh)
    var auto by mutableStateOf(prefs.autoExit)

    fun refresh() {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val (g, o) = withContext(Dispatchers.IO) { GameRepo.games(ctx, prefs.extraGames) to GameRepo.others(ctx, prefs.extraGames) }
            games = g
            others = o
            if (selected != null && g.none { it.pkg == selected }) selected = null
            if (selected == null) selected = g.firstOrNull()?.pkg
            analyze()
        }
    }

    fun select(pkg: String) {
        selected = pkg
        prefs.selectedGame = pkg
        analyze()
    }

    private fun analyze() {
        viewModelScope.launch {
            val p = withContext(Dispatchers.IO) { DeviceProbe.profile(getApplication()) }
            profile = p
            rec = GamePlanner.plan(p)
        }
    }

    fun addGame(pkg: String) {
        prefs.extraGames = prefs.extraGames + pkg
        prefs.selectedGame = pkg
        selected = pkg
        refresh()
    }

    fun removeExtra(pkg: String) {
        prefs.extraGames = prefs.extraGames - pkg
        refresh()
    }

    fun persistOptions() {
        prefs.killBackground = kill
        prefs.blockNetwork = net
        prefs.keepGoogleServices = gms
        prefs.silenceNotifications = dnd
        prefs.forceRefresh = hz
        prefs.autoExit = auto
    }

    /** Permissions the currently enabled options depend on. */
    fun neededPerms(): List<Perm> = buildList {
        if (net) add(Perm.VPN)
        if (dnd) add(Perm.DND)
        if (hz) add(Perm.WRITE_SETTINGS)
        if (auto || kill) add(Perm.USAGE)
        add(Perm.NOTIFICATIONS)
    }.distinct()
}

/** Section 5: pick a game, see the device-tuned settings and run "focus on this game only" mode. */
@Composable
fun GameScreen(perms: PermState, onBack: () -> Unit) {
    val vm: GameViewModel = viewModel()
    val ctx = LocalContext.current
    val boost by BoostState.flow.collectAsStateWithLifecycle()
    var picker by remember { mutableStateOf(false) }
    var missingDialog by remember { mutableStateOf<List<Perm>?>(null) }
    LaunchedEffect(Unit) { vm.refresh() }

    fun launch() {
        val pkg = vm.selected ?: return
        vm.persistOptions()
        GameBoostService.start(ctx, pkg)
        val i = GameRepo.launchIntent(ctx, pkg)
        if (i != null) ctx.startActivity(i) else Toast.makeText(ctx, "ما كدرت أفتح اللعبة", Toast.LENGTH_SHORT).show()
    }

    Page(Sec.GAME.title, onBack, glow = Sec.GAME.a) {
        LazyColumn(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (boost.active) {
                item { ActiveCard(boost.pkg, boost.gameSeen, boost.tempC, boost.hz, boost.killedApps, boost.freedBytes, boost.vpn, boost.dnd, boost.notes) { GameBoostService.stop(ctx) } }
            } else if (boost.notes.isNotEmpty()) {
                item { Card(color = C.card2) { boost.notes.forEach { Text(it, color = C.ok, fontSize = 14.sp) } } }
            }

            if (!boost.active) item {
                SectionHero(Sec.GAME, "اختار لعبتك، شوف أنسب إعدادات لجهازك، وشغّل وضع التركيز: يوقف خلفية التطبيقات وينقطع الإنترنت عن غير اللعبة، وكل شي يرجع لما تطلع.") {}
            }
            item { H("ألعابك") }
            if (vm.games.isEmpty()) item { Dim("ما لقيت ألعاب مثبتة. تكدر تضيف أي تطبيق يدوياً من الزر تحت.") }
            items(vm.games, key = { it.pkg }) { g ->
                val sel = g.pkg == vm.selected
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(if (sel) C.card2 else C.card)
                        .border(if (sel) 2.dp else 0.dp, if (sel) C.gold else C.card, RoundedCornerShape(16.dp))
                        .clickable { vm.select(g.pkg) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(g.pkg, 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(g.label, color = C.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Dim(if (g.detected) "لعبة" else "مضافة يدوياً")
                    }
                    if (sel) Chip("مختارة", C.gold)
                }
            }
            item { Ghost("+ إضافة لعبة/تطبيق يدوياً", color = C.accent) { picker = true } }

            val sel = vm.games.firstOrNull { it.pkg == vm.selected }
            val rec = vm.rec
            val prof = vm.profile
            if (sel != null && rec != null && prof != null) {
                item {
                    Card {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(sel.pkg, 72.dp)
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(sel.label, color = C.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                Dim(sel.pkg)
                            }
                        }
                        Gap(10.dp)
                        H("مواصفات جهازك")
                        Labeled("المعالج", prof.socName)
                        Labeled("كرت الشاشة (GPU)", prof.gpuName.ifBlank { "غير معروف" })
                        Labeled("الرام", "${prof.ramMb / 1024} GB")
                        Labeled("الأنوية", "${prof.cores}")
                        Labeled("معدلات الشاشة", prof.supportedHz.joinToString(" / ") { "${it.toInt()}Hz" })
                        Labeled("الحرارة الآن", "${"%.1f".format(prof.batteryTempC)}°م", if (prof.batteryTempC >= 41f) C.danger else C.ok)
                    }
                }
                item {
                    Card(color = C.card2, border = C.gold.copy(alpha = 0.45f)) {
                        H("الأنسب لجهازك")
                        Gap(4.dp)
                        Labeled("جودة الرسوم داخل اللعبة", rec.preset, C.gold)
                        Labeled("الإطارات (FPS)", "${rec.targetFps}", C.gold)
                        Labeled("معدل تحديث الشاشة", "${rec.refreshHz.toInt()} Hz", C.gold)
                        Gap(6.dp)
                        rec.reasons.forEach { Dim("• $it") }
                        Gap(8.dp)
                        Text(
                            "تنبيه: أندرويد يمنع أي تطبيق من تغيير رسوم لعبة ثانية من برّا. التطبيق يضبط الهيرتز على النظام تلقائياً، أما جودة الرسوم والإطارات فتختارها انت من إعدادات اللعبة نفسها بنفس القيم أعلاه.",
                            color = C.dim, fontSize = 12.sp,
                        )
                    }
                }
                item {
                    Card {
                        H("شنو يسوي وضع التركيز")
                        Opt("أوقف عمليات الخلفية للتطبيقات", vm.kill) { vm.kill = it }
                        Opt("قطع الإنترنت عن باقي التطبيقات (VPN محلي)", vm.net) { vm.net = it }
                        if (vm.net) Opt("  خلّي خدمات جوجل شغالة (تسجيل دخول الألعاب)", vm.gms) { vm.gms = it }
                        Opt("سكّت الإشعارات (عدم الإزعاج)", vm.dnd) { vm.dnd = it }
                        Opt("ثبّت معدل التحديث على ${rec.refreshHz.toInt()}Hz", vm.hz) { vm.hz = it }
                        Opt("لما تسكّر اللعبة رجّع كل شي تلقائياً", vm.auto) { vm.auto = it }
                        Gap(4.dp)
                        Dim("اللعبة نفسها تبقى متصلة بالإنترنت. عند الإيقاف: الإنترنت، الإشعارات، والهيرتز يرجعون لحالتهم الأصلية، والتطبيقات تشتغل طبيعي.")
                    }
                }
                item { NeedPerms(perms, vm.neededPerms()) }
                item {
                    if (!boost.active) {
                        Primary("شغّل وضع التركيز وافتح ${sel.label}", Modifier.fillMaxWidth(), color = C.gold) {
                            val miss = perms.missing(vm.neededPerms())
                            if (miss.isEmpty()) launch() else missingDialog = miss
                        }
                    }
                }
            }
            item { Gap(28.dp) }
        }
    }

    missingDialog?.let { miss ->
        AlertDialog(
            onDismissRequest = { missingDialog = null },
            title = { Text("صلاحيات ناقصة") },
            text = { Text("هذي الميزات ما تشتغل بدون: " + miss.joinToString("، ") { it.title } + ".\nتبي تمنحها أو تشغّل بدونها؟") },
            confirmButton = { TextButton(onClick = { missingDialog = null; perms.request(miss.first()) }) { Text("امنح") } },
            dismissButton = { TextButton(onClick = { missingDialog = null; launch() }) { Text("شغّل بدونها") } },
        )
    }

    if (picker) {
        AlertDialog(
            onDismissRequest = { picker = false },
            title = { Text("اختر تطبيق") },
            text = {
                LazyColumn(Modifier.height(380.dp)) {
                    items(vm.others, key = { it.pkg }) { a ->
                        Row(
                            Modifier.fillMaxWidth().clickable { picker = false; vm.addGame(a.pkg) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(a.pkg, 36.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(a.label, fontSize = 15.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { picker = false }) { Text("إغلاق") } },
        )
    }
}

@Composable
private fun Opt(text: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = C.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(value, onChange)
    }
}

@Composable
private fun ActiveCard(
    pkg: String?, seen: Boolean, temp: Float, hz: Float, killed: Int, freed: Long, vpn: Boolean, dnd: Boolean,
    notes: List<String>, onStop: () -> Unit,
) {
    Card(color = C.card2) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (pkg != null) AppIcon(pkg, 56.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("وضع التركيز شغّال", color = C.gold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Dim(if (seen) "اللعبة بالواجهة" else "بانتظار فتح اللعبة…")
            }
        }
        Gap(8.dp)
        Labeled("الإنترنت عن باقي التطبيقات", if (vpn) "مقطوع" else "شغّال", if (vpn) C.gold else C.dim)
        Labeled("الإشعارات", if (dnd) "مسكّتة" else "عادية", if (dnd) C.gold else C.dim)
        Labeled("معدل التحديث", if (hz > 0) "${hz.toInt()}Hz" else "بدون تغيير")
        Labeled("تطبيقات أُوقفت خلفيتها", "$killed")
        Labeled("رام متحررة", Fmt.bytes(freed), C.ok)
        if (temp > 0) Labeled("الحرارة", "${"%.1f".format(temp)}°م", if (temp >= 41f) C.danger else C.ok)
        notes.forEach { Dim("• $it") }
        Gap(8.dp)
        Primary("إيقاف وإرجاع كل شي", Modifier.fillMaxWidth(), color = C.danger, onClick = onStop)
    }
}
