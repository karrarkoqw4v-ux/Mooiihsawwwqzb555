package com.devicecare.app.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.devicecare.app.core.Perm
import com.devicecare.app.core.Prefs
import com.devicecare.app.game.DeviceProbe
import com.devicecare.app.game.FocusConfig
import com.devicecare.app.game.FocusKeys
import com.devicecare.app.game.GameRepo

/** Reads/writes focus-mode settings straight to [Prefs]; `tick` makes the UI re-read after each change. */
class FocusViewModel(app: Application) : AndroidViewModel(app) {
    val prefs = Prefs(app)
    private var tick by mutableIntStateOf(0)
    val cfg: FocusConfig get() { tick; return FocusConfig(prefs) }
    fun setB(k: String, v: Boolean) { prefs.putB(k, v); tick++ }
    fun setI(k: String, v: Int) { prefs.putI(k, v); tick++ }
    fun setKeep(set: Set<String>) { prefs.putSet(FocusKeys.KEEP_APPS, set); tick++ }
    val supportedHz: List<Int> by lazy { DeviceProbe.profile(app).supportedHz.map { it.toInt() }.distinct().sorted() }

    fun applyPreset(kind: Int) {
        if (kind == 1) com.devicecare.app.game.FocusPresets.weak(prefs, supportedHz) else com.devicecare.app.game.FocusPresets.strong(prefs, supportedHz)
        tick++
    }

    /** Permissions the currently enabled options depend on. */
    fun neededPerms(): List<Perm> = buildList {
        val c = cfg
        if (c.dnd) add(Perm.DND)
        if (c.blockCalls || c.blockNotifs) add(Perm.LISTENER)
        if ((c.hzOverlay && c.hz) || c.hud || c.bubble) add(Perm.OVERLAY)
        if (c.guard || c.cpuLock) add(Perm.BATTERY)
        if (c.hz || c.brightLock || c.screenOn || c.rotate || c.hapticOff) add(Perm.WRITE_SETTINGS)
        if (c.autoExit || c.kill) add(Perm.USAGE)
        add(Perm.NOTIFICATIONS)
    }.distinct()
}

@Composable
fun FocusSettingsScreen(perms: PermState, onBack: () -> Unit) {
    val vm: FocusViewModel = viewModel()
    val c = vm.cfg
    val ctx = LocalContext.current
    var picker by remember { mutableStateOf(false) }

    Page("إعدادات وضع التركيز", onBack, glow = Sec.GAME.a) {
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("كل شي هنا ينحفظ ويتطبّق وقت تشغيل وضع التركيز، وينرجع لحالته الأصلية لما تطلع.", color = C.dim, fontSize = 13.sp, lineHeight = 20.sp)
            }
            item { NeedPerms(perms, vm.neededPerms()) }
            item {
                Group("ملف جاهز حسب جهازك", Ic.ROCKET, C.accent) {
                    Dim("اختار نوع جهازك وتنحط كل الإعدادات المناسبة دفعة وحدة، وبعدها تقدر تعدّل أي شي.")
                    Gap(8.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Primary("جهاز ضعيف", Modifier.weight(1f), color = if (c.profile == 1) C.accent else C.dim) { vm.applyPreset(1) }
                        Primary("جهاز قوي", Modifier.weight(1f), color = if (c.profile == 2) C.accent else C.dim) { vm.applyPreset(2) }
                    }
                    Gap(6.dp)
                    Dim(when (c.profile) {
                        1 -> "مطبّق: ملف الجهاز الضعيف (منع قوي للخلفية، 60Hz، سطوع أقل، توفير حرارة)."
                        2 -> "مطبّق: ملف الجهاز القوي (أعلى هيرتز، قفل بنافذة شفافة، قفل واي فاي ومعالج)."
                        else -> "ما اخترت ملف بعد، الإعدادات الحالية يدوية."
                    })
                }
            }
            item {
                Group("منع المكالمات والإزعاج", Ic.BELL, C.danger) {
                    Sw("ارفض مكالمات التطبيقات تلقائياً", "واتساب، تيك توك، إنستغرام، ماسنجر، تلغرام… ينضغط عليها «رفض» بدالك ويتوقف التطبيق", c.blockCalls) { vm.setB(FocusKeys.BLOCK_CALLS, it) }
                    Sw("أخفِ كل إشعارات التطبيقات", "تنخفي وقت اللعب وترجع بعدين (ما تنحذف)", c.blockNotifs) { vm.setB(FocusKeys.BLOCK_NOTIFS, it) }
                    Dim("صوت اللعبة والمنبهات يظلون شغالين دائماً.")
                }
            }
            item {
                Group("حارس الجلسة", Ic.SHIELD, C.danger) {
                    Sw("شغّل الحارس", "أي تطبيق يحاول يشتغل بالخلفية أثناء اللعب ينوقف فوراً", c.guard) { vm.setB(FocusKeys.GUARD, it) }
                    if (c.guard) {
                        Label("يفحص كل")
                        Seg(listOf("1 ث" to 1, "2 ث" to 2, "3 ث" to 3, "5 ث" to 5), c.guardSec) { vm.setI(FocusKeys.GUARD_SEC, it) }
                        Sw("أوقف الخدمات الأمامية", "أي تطبيق يشغّل خدمة (تحديث، مزامنة، تحميل) ينوقف", c.killFgs) { vm.setB(FocusKeys.KILL_FGS, it) }
                    }
                    Label("نظّف تلقائياً إذا الرام الفاضية أقل من")
                    Seg(listOf("لا" to 0, "15%" to 15, "25%" to 25, "35%" to 35), c.ramFloor) { vm.setI(FocusKeys.RAM_FLOOR, it) }
                }
            }
            item {
                Group("ثبات الهيرتز والفريمات", Ic.SCREEN, C.cyan) {
                    Sw("قفل الهيرتز بنافذة شفافة", "أقوى طريقة: نافذة 1 بكسل تطلب أعلى معدل، حتى لو اللعبة على HDR وأعلى دقة", c.hzOverlay) { vm.setB(FocusKeys.HZ_OVERLAY, it) }
                    Sw("دائرة التحكم السريع", "دائرة شفافة صغيرة: ضغطة = تحسين الاستجابة، ضغطة طويلة = قائمة، اسحبها لأي مكان وتثبت فيه", c.bubble) { vm.setB(FocusKeys.BUBBLE, it) }
                    var testMsg by remember { mutableStateOf<String?>(null) }
                    Ghost("جرّب الدائرة الآن", color = C.accent) { com.devicecare.app.game.FloatBubble.toggleTest(ctx) { testMsg = it } }
                    testMsg?.let { Dim(it) }
                    Sw("عدّاد عائم فوق اللعبة", "شريط بطراز الألعاب: Hz + ping + رام + حرارة. اسحبه، ضغطتين = إخفاء/إظهار، ضغطة طويلة = تحسين أقوى", c.hud) { vm.setB(FocusKeys.HUD, it) }
                    if (c.hud) { Label("شكل العدّاد"); Seg(listOf("زجاج شفاف" to 0, "أحمر ألعاب" to 1), c.hudStyle) { vm.setI(FocusKeys.HUD_STYLE, it) } }
                    Sw("أعد التثبيت كل 10 ثواني", "إذا النظام حاول يرجّع المعدل، يرجع يثبّته", c.hzReapply) { vm.setB(FocusKeys.HZ_REAPPLY, it) }
                    Label("لما يسخن الجهاز نزّل المعدل إلى")
                    Seg(listOf("تلقائي" to 0) + vm.supportedHz.filter { it <= 120 }.map { "${it}Hz" to it }, c.coolHz) { vm.setI(FocusKeys.COOL_HZ, it) }
                    Dim("المعدل الأعلى المتاح على جهازك: ${vm.supportedHz.maxOrNull() ?: "—"}Hz. التطبيق ما يقدر يرفع الشاشة فوق اللي يدعمه الجهاز.")
                }
            }
            item {
                Group("الأداء والاتصال", Ic.BOLT, C.gold) {
                    Sw("واي فاي بأقل تأخير", "يقفل الواي فاي على وضع الأداء العالي (يقلل الـ ping والتقطيع)", c.wifiLock) { vm.setB(FocusKeys.WIFI_LOCK, it) }
                    Sw("منع نوم المعالج", "يمنع النظام من تهدئة المعالج وقت اللعب (يستهلك بطارية أكثر)", c.cpuLock) { vm.setB(FocusKeys.CPU_LOCK, it) }
                    Sw("أوقف المزامنة التلقائية", "يوقف مزامنة الحسابات بالخلفية وقت اللعب ويرجعها بعدين", c.syncOff) { vm.setB(FocusKeys.SYNC_OFF, it) }
                    Sw("استجب لحرارة النظام فوراً", "يتفاعل مباشرة لما النظام يعلن حرارة متوسطة أو عالية", c.thermalListen) { vm.setB(FocusKeys.THERMAL_LISTEN, it) }
                }
            }

            item {
                Group("الشبكة والتطبيقات", Ic.NET, C.cyan) {
                    Sw("أوقف عمليات الخلفية", "يطفّي تطبيقاتك الخلفية ويحرر رام (مو القفل ولا الكيبورد ولا المكالمات)", c.kill) { vm.setB(FocusKeys.KILL, it) }
                    Sw("إيقاف قوي", "يوقف حتى التطبيقات اللي ما إلها أيقونة (خدمات خلفية) ويكرر العملية مرتين", c.strong) { vm.setB(FocusKeys.STRONG, it) }
                    Row(Modifier.fillMaxWidth().clickable { picker = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("تطبيقات مستثناة", color = C.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Dim("تبقى شغالة ومتصلة (مثل واتساب أو موسيقى) — ${c.keepApps.size} تطبيق")
                        }
                        Glyph(Ic.CHEVRON, C.dim, 20.dp)
                    }
                    Label("كرر الإيقاف كل")
                    Seg(listOf("لا" to 0, "3 د" to 3, "5 د" to 5, "10 د" to 10), c.reKillMin) { vm.setI(FocusKeys.RE_KILL_MIN, it) }
                }
            }

            item {
                Group("الإشعارات والمكالمات", Ic.BELL, C.gold) {
                    Sw("سكّت الإشعارات", "عدم الإزعاج وقت اللعب", c.dnd) { vm.setB(FocusKeys.DND, it) }
                    if (c.dnd) {
                        Label("المستوى")
                        Seg(listOf("أولوية" to FocusKeys.DND_PRIORITY, "منبهات بس" to FocusKeys.DND_ALARMS, "صمت تام" to FocusKeys.DND_NONE), c.dndMode) { vm.setI(FocusKeys.DND_MODE, it) }
                        Sw("اسمح بمكالمات الشبكة العادية", "المكالمات العادية من المفضّلين تدخل (غير واتساب وتيك توك وإنستغرام)", c.allowCalls) { vm.setB(FocusKeys.ALLOW_CALLS, it) }
                    }
                }
            }

            item {
                Group("الشاشة والأداء", Ic.SCREEN, C.accent) {
                    Sw("ثبّت معدل التحديث", "يخلي الشاشة على أعلى سلاسة (بعض الأجهزة تتجاهله)", c.hz) { vm.setB(FocusKeys.HZ, it) }
                    if (c.hz) {
                        Label("المعدل")
                        Seg(listOf("تلقائي" to 0) + vm.supportedHz.map { "${it}Hz" to it }, c.hzTarget) { vm.setI(FocusKeys.HZ_TARGET, it) }
                    }
                    Sw("ثبّت السطوع", "يوقف السطوع التلقائي ويثبّته على المستوى اللي تحدده", c.brightLock) { vm.setB(FocusKeys.BRIGHT_LOCK, it) }
                    if (c.brightLock) {
                        Label("السطوع ${c.bright}%")
                        var v by remember { mutableIntStateOf(c.bright) }
                        Slider(v.toFloat(), { v = it.toInt() }, valueRange = 10f..100f, onValueChangeFinished = { vm.setI(FocusKeys.BRIGHT, v) },
                            colors = SliderDefaults.colors(thumbColor = C.accent, activeTrackColor = C.accent, inactiveTrackColor = Color.White.copy(alpha = 0.12f)))
                    }
                    Sw("لا تطفّي الشاشة", "مهلة الشاشة 30 دقيقة وقت اللعب", c.screenOn) { vm.setB(FocusKeys.SCREEN_ON, it) }
                    Sw("فعّل التدوير التلقائي", "حتى ما تعلق الشاشة عمودي", c.rotate) { vm.setB(FocusKeys.ROTATE, it) }
                    Sw("طفّي الاهتزاز وأصوات اللمس", "أقل تشتيت وأقل استهلاك", c.hapticOff) { vm.setB(FocusKeys.HAPTIC_OFF, it) }
                }
            }

            item {
                Group("الحماية والحرارة", Ic.FIRE, C.danger) {
                    Sw("رجّع كل شي لما تسكّر اللعبة", "ينهي الجلسة تلقائياً ويرجّع الإعدادات", c.autoExit) { vm.setB(FocusKeys.AUTO_EXIT, it) }
                    Label("نبّهني إذا الحرارة وصلت")
                    Seg(listOf("لا" to 0, "41°" to 41, "43°" to 43, "45°" to 45), c.tempAlert) { vm.setI(FocusKeys.TEMP_ALERT, it) }
                    if (c.tempAlert > 0) Sw("تبريد تلقائي", "يرجّع الهيرتز لـ 60 ويوقف الخلفية لما تسخن", c.autoCool) { vm.setB(FocusKeys.AUTO_COOL, it) }
                    Label("نبّهني إذا البطارية نزلت لـ")
                    Seg(listOf("لا" to 0, "10%" to 10, "15%" to 15, "20%" to 20), c.battAlert) { vm.setI(FocusKeys.BATT_ALERT, it) }
                }
            }
            item { Gap(24.dp) }
        }
    }

    if (picker) {
        val apps = remember { (GameRepo.games(ctx, vm.prefs.extraGames) + GameRepo.others(ctx, vm.prefs.extraGames)).distinctBy { it.pkg } }
        var chosen by remember { mutableStateOf(c.keepApps) }
        AlertDialog(
            onDismissRequest = { picker = false },
            title = { Text("تطبيقات تبقى شغالة") },
            text = {
                LazyColumn(Modifier.height(380.dp)) {
                    items(apps, key = { it.pkg }) { a ->
                        Row(
                            Modifier.fillMaxWidth().clickable { chosen = if (a.pkg in chosen) chosen - a.pkg else chosen + a.pkg }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(a.pkg, 36.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(a.label, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            Switch(a.pkg in chosen, { chosen = if (it) chosen + a.pkg else chosen - a.pkg })
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { vm.setKeep(chosen); picker = false }) { Text("حفظ") } },
            dismissButton = { TextButton(onClick = { picker = false }) { Text("إلغاء") } },
        )
    }
}

@Composable
fun Group(title: String, icon: Ic, color: Color, content: @Composable () -> Unit) {
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IosBadge(icon, color, 36.dp)
            Spacer(Modifier.width(10.dp))
            Text(title, color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
        }
        Gap(6.dp)
        content()
    }
}

@Composable
fun Sw(title: String, desc: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = C.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(desc, color = C.dim, fontSize = 12.sp, lineHeight = 17.sp)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            value, onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF34C759), checkedThumbColor = Color.White, uncheckedTrackColor = Color.White.copy(alpha = 0.14f), uncheckedThumbColor = Color.White, uncheckedBorderColor = Color.Transparent),
        )
    }
}

@Composable
fun Label(t: String) = Text(t, color = C.dim, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))

/** iOS-style segmented control. */
@Composable
fun Seg(options: List<Pair<String, Int>>, selected: Int, onPick: (Int) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(Modifier.fillMaxWidth().clip(shape).background(Color.White.copy(alpha = 0.07f)).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        options.forEach { (label, v) ->
            val on = v == selected
            Box(
                Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (on) Color.White.copy(alpha = 0.20f) else Color.Transparent)
                    .clickable { onPick(v) },
                contentAlignment = Alignment.Center,
            ) { Text(label, color = if (on) C.text else C.dim, fontSize = 13.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Medium, maxLines = 1) }
        }
    }
}
