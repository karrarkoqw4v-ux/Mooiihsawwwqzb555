package com.matjari.app

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.io.File

const val RELEASE_URL = "https://github.com/karrarkoqw4v-ux/Mooiihsawwwqzb555/releases/download/matjari-latest/Matjari.apk"

object Updater {
    fun currentCode(ctx: Context): Int = runCatching { androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(ctx.packageManager.getPackageInfo(ctx.packageName, 0)).toInt() }.getOrDefault(1)
    private fun file(ctx: Context) = File(ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "matjari-update.apk")

    /** يبدأ التنزيل في الخلفية مع إشعار تقدّم في أعلى الجهاز */
    fun download(ctx: Context, url: String, name: String): Long {
        file(ctx).delete()
        val r = DownloadManager.Request(Uri.parse(url)).setTitle("تحديث متجري").setDescription(if (name.isNotEmpty()) "الإصدار $name" else "جاري تنزيل التحديث")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setMimeType("application/vnd.android.package-archive")
            .setDestinationInExternalFilesDir(ctx, Environment.DIRECTORY_DOWNLOADS, "matjari-update.apk")
        return (ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(r)
    }
    /** (الحالة, المنزّل, الحجم) — الحالة: 0 غير معروف، 1 جارٍ، 2 تم، 3 فشل */
    fun progress(ctx: Context, id: Long): Triple<Int, Long, Long> {
        val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        dm.query(DownloadManager.Query().setFilterById(id))?.use { c ->
            if (!c.moveToFirst()) return Triple(3, 0, 0)
            val st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)); val tot = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
            return Triple(when (st) { DownloadManager.STATUS_SUCCESSFUL -> 2; DownloadManager.STATUS_FAILED -> 3; else -> 1 }, done, tot)
        }
        return Triple(0, 0, 0)
    }
    fun install(ctx: Context) {
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return
        }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fp", file(ctx))
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** شاشة "لحظة من فضلك للتحقق..." المتحركة */
@Composable
private fun CheckingOverlay() {
    val t = rememberInfiniteTransition(label = "chk")
    val pulse by t.animateFloat(0.85f, 1.15f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
    val rot by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "r")
    Column(Modifier.fillMaxWidth().padding(vertical = 36.dp).clip(RoundedCornerShape(24.dp)).background(Color.Black.copy(alpha = .28f)).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(96.dp), Alignment.Center) {
            Box(Modifier.size(96.dp).scale(pulse).alpha(.25f).clip(CircleShape).background(C.P))
            androidx.compose.material3.CircularProgressIndicator(Modifier.size(72.dp).then(Modifier), color = C.PSoft, strokeWidth = 5.dp)
            Ico("refresh", Color.White, 30.dp)
        }
        Spacer(Modifier.height(20.dp))
        T("لحظة من فضلك للتحقق . . .", 18, Color.White, true, align = TextAlign.Center)
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { i ->
                val a by t.animateFloat(.25f, 1f, infiniteRepeatable(tween(600, delayMillis = i * 200), RepeatMode.Reverse), label = "d$i")
                Box(Modifier.size(10.dp).alpha(a).clip(CircleShape).background(C.PSoft))
            }
        }
    }
}

@Composable
fun UpdatesScreen(st: AppState) = Page {
    val ctx = LocalContext.current
    var phase by remember { mutableStateOf("idle") }          // idle | checking | found | none | down | done | fail
    var info by remember { mutableStateOf(JSONObject()) }
    var dlId by remember { mutableStateOf(st.prefs.getLong("dlId", -1L)) }
    var prog by remember { mutableStateOf(0f) }; var sizeTxt by remember { mutableStateOf("") }
    val cur = Updater.currentCode(ctx)
    LaunchedEffect(phase) {
        if (phase == "checking") {
            val t0 = System.currentTimeMillis()
            val o = runCatching { Db.obj("config/update") }.getOrNull()
            val wait = 1800 - (System.currentTimeMillis() - t0); if (wait > 0) delay(wait)
            if (o != null && o.optInt("code") > cur && o.optString("url").isNotEmpty()) { info = o; phase = "found" } else phase = "none"
        }
        if (phase == "down") while (phase == "down") {
            val (s, d, tot) = Updater.progress(ctx, dlId)
            if (tot > 0) { prog = d.toFloat() / tot; sizeTxt = "${d / 1048576} / ${tot / 1048576} ميغابايت" }
            if (s == 2) phase = "done" else if (s == 3 || s == 0) phase = "fail"
            delay(500)
        }
    }
    Header("التحديثات التلقائية", { st.back() })
    Column(Modifier.fillMaxWidth().card(20.dp).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(70.dp).clip(CircleShape).background(C.P.copy(alpha = .2f)), Alignment.Center) { Ico("refresh", C.PSoft, 36.dp) }
        T("متجري", 20, bold = true, modifier = Modifier.padding(top = 10.dp)); T("رقم إصدارك الحالي: $cur", 13, C.Muted)
    }
    Spacer(Modifier.height(14.dp))
    when (phase) {
        "idle" -> PrimaryBtn("التحقق من وجود تحديث") { phase = "checking" }
        "checking" -> CheckingOverlay()
        "none" -> { Column(Modifier.fillMaxWidth().card(18.dp).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) { Ico("check", C.Ok, 40.dp, 3f); T("أنت تستخدم آخر إصدار", 17, bold = true, modifier = Modifier.padding(top = 8.dp)); T("لا توجد تحديثات جديدة حالياً", 13, C.Muted) }
            Spacer(Modifier.height(12.dp)); PrimaryBtn("تحقق مرة أخرى", outline = true) { phase = "checking" } }
        "found" -> Column(Modifier.fillMaxWidth().card(18.dp).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Ico("gift", C.Warn, 30.dp); Spacer(Modifier.width(10.dp)); Column { T("لقينا تحديث جديد!", 18, bold = true); T("الإصدار ${info.optString("name").ifEmpty { info.optInt("code").toString() }}" + (if (info.optString("size").isNotEmpty()) " • ${info.optString("size")}" else ""), 12, C.Muted) } }
            if (info.optString("notes").isNotEmpty()) T(info.optString("notes"), 14, C.Sub, modifier = Modifier.padding(top = 12.dp))
            Spacer(Modifier.height(14.dp))
            PrimaryBtn("تنزيل التحديث") { dlId = Updater.download(ctx, info.optString("url"), info.optString("name")); st.prefs.edit().putLong("dlId", dlId).apply(); prog = 0f; phase = "down" }
        }
        "down" -> Column(Modifier.fillMaxWidth().card(18.dp).padding(18.dp)) {
            T("جاري التنزيل...", 17, bold = true)
            Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(10.dp).clip(CircleShape).background(C.Line)) { Box(Modifier.fillMaxWidth(prog.coerceIn(0.02f, 1f)).fillMaxHeight().background(C.Btn)) }
            T("${(prog * 100).toInt()}%  $sizeTxt", 12, C.Muted, modifier = Modifier.padding(top = 6.dp))
            T("تقدر تخرج من الشاشة أو التطبيق، التنزيل يكمل بالخلفية ويظهر تقدّمه في إشعارات الجهاز.", 12, C.Sub, modifier = Modifier.padding(top = 8.dp))
        }
        "done" -> Column(Modifier.fillMaxWidth().card(18.dp).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Ico("check", C.Ok, 40.dp, 3f); T("اكتمل التنزيل", 17, bold = true, modifier = Modifier.padding(8.dp))
            PrimaryBtn("تثبيت الآن") { Updater.install(ctx) }
        }
        "fail" -> { T("تعذّر التنزيل، تحقق من الاتصال وحاول مرة أخرى", 14, C.Danger, align = TextAlign.Center); Spacer(Modifier.height(10.dp)); PrimaryBtn("إعادة المحاولة") { phase = "checking" } }
    }
}

/** لوحة المسؤول: نشر تحديث */
@Composable
fun AdmUpdateScreen(st: AppState) = Page {
    val ctx = LocalContext.current
    var code by remember { mutableStateOf("") }; var name by remember { mutableStateOf("") }; var url by remember { mutableStateOf(RELEASE_URL) }
    var notes by remember { mutableStateOf("") }; var size by remember { mutableStateOf("") }; var notify by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { Db.obj("config/update")?.let { code = it.optInt("code").toString(); name = it.optString("name"); url = it.optString("url").ifEmpty { RELEASE_URL }; notes = it.optString("notes"); size = it.optString("size") } }
    Header("التحديثات التلقائية", { st.back() })
    T("رقم الإصدار الحالي المثبّت عندك: ${Updater.currentCode(ctx)}. ارفع نسخة جديدة إلى الرابط، وضع رقماً أكبر من رقم المستخدمين، فيظهر لهم التحديث عند الضغط على زر التحديثات (أو تلقائياً بإشعار).", 12, C.Muted, modifier = Modifier.padding(bottom = 8.dp))
    Labeled("رقم الإصدار (أكبر من الحالي)", code, "مثال: ${Updater.currentCode(ctx) + 1}", KeyboardType.Number) { code = it.filter(Char::isDigit).take(6) }
    Labeled("اسم الإصدار", name, "مثال: 1.1.0") { name = it }
    Labeled("رابط ملف APK", url, "https://...") { url = it }
    Labeled("حجم الملف (اختياري)", size, "مثال: 12 ميغابايت") { size = it }
    Labeled("ما الجديد؟", notes, "اكتب مميزات النسخة") { notes = it }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).click { notify = !notify }, verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Switch(notify, { notify = it }); Spacer(Modifier.width(10.dp)); T("إرسال إشعار للمستخدمين بوجود التحديث", 14)
    }
    PrimaryBtn("نشر التحديث") {
        val c = code.toIntOrNull() ?: 0
        if (c <= 0 || !url.startsWith("http")) { st.say("أدخل رقم الإصدار والرابط بشكل صحيح"); return@PrimaryBtn }
        st.run {
            Db.put("config/update", JSONObject().put("code", c).put("name", name).put("url", url).put("notes", notes).put("size", size).put("ts", System.currentTimeMillis()))
            if (notify) Db.push("broadcasts", JSONObject().put("title", "تحديث جديد لمتجري").put("text", notes.ifEmpty { "نسخة جديدة متاحة. افتح الإعدادات ثم التحديثات التلقائية." }).put("details", "").put("active", true).put("notify", true).put("ts", System.currentTimeMillis()))
            st.say("تم نشر التحديث"); st.back()
        }
    }
    SmallBtn("إلغاء التحديث الحالي", C.Danger, Modifier.fillMaxWidth().padding(top = 8.dp)) { st.run { Db.delete("config/update"); st.say("تم الإلغاء"); st.back() } }
}
