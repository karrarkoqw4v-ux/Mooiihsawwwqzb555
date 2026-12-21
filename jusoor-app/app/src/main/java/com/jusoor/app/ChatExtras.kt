package com.jusoor.app

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class GItem(val uri: Uri, val video: Boolean, val dur: Long)

private fun galleryPerms(): Array<String> =
    if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
    else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

private fun loadGallery(): List<GItem> {
    val out = ArrayList<GItem>()
    try {
        val q = Store.ctx.contentResolver.query(MediaStore.Files.getContentUri("external"),
            arrayOf(MediaStore.Files.FileColumns._ID, MediaStore.Files.FileColumns.MEDIA_TYPE, MediaStore.Video.VideoColumns.DURATION),
            "${MediaStore.Files.FileColumns.MEDIA_TYPE}=? OR ${MediaStore.Files.FileColumns.MEDIA_TYPE}=?",
            arrayOf(MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(), MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString()),
            "${MediaStore.Files.FileColumns.DATE_ADDED} DESC")
        q?.use { c ->
            while (c.moveToNext() && out.size < 400) {
                val id = c.getLong(0); val vid = c.getInt(1) == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
                val base = if (vid) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                out.add(GItem(ContentUris.withAppendedId(base, id), vid, if (vid) c.getLong(2) else 0))
            }
        }
    } catch (_: Throwable) {}
    return out
}

@Composable
fun rememberGallery(): Triple<List<GItem>, Boolean, () -> Unit> {
    val ctx = LocalContext.current
    fun has() = galleryPerms().all { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
    var ok by remember { mutableStateOf(has()) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { ok = has() }
    var items by remember { mutableStateOf<List<GItem>>(emptyList()) }
    LaunchedEffect(ok) { if (ok) items = withContext(Dispatchers.IO) { loadGallery() } else perm.launch(galleryPerms()) }
    return Triple(items, ok) { perm.launch(galleryPerms()) }
}

@Composable
fun GThumbPublic(g: GItem, mod: Modifier) = GThumb(g, mod)

private val thumbCache = HashMap<Uri, Bitmap?>()

@Composable
private fun GThumb(g: GItem, mod: Modifier) {
    val bmp by produceState<Bitmap?>(thumbCache[g.uri], g.uri) {
        if (value == null) value = withContext(Dispatchers.IO) {
            try {
                val b = if (Build.VERSION.SDK_INT >= 29) Store.ctx.contentResolver.loadThumbnail(g.uri, Size(240, 240), null) else null
                thumbCache[g.uri] = b; b
            } catch (_: Throwable) { null }
        }
    }
    Box(mod.background(Color(0xFF262626))) { bmp?.let { androidx.compose.foundation.Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
}

@Composable
fun GallerySheet(onClose: () -> Unit, onDone: (List<Uri>) -> Unit) {
    val ctx = LocalContext.current
    fun has() = galleryPerms().all { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
    var ok by remember { mutableStateOf(has()) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { ok = has() }
    var items by remember { mutableStateOf<List<GItem>>(emptyList()) }
    val sel = remember { mutableStateListOf<Uri>() }
    LaunchedEffect(ok) { if (ok) items = withContext(Dispatchers.IO) { loadGallery() } }
    LaunchedEffect(Unit) { if (!ok) perm.launch(galleryPerms()) }
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).tap { onClose() }) {
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.72f).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(Color(0xFF111111)).tap {}) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp).size(40.dp, 4.dp).clip(CircleShape).background(Color(0xFF555555)))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).tap { onClose() }, contentAlignment = Alignment.Center) { Ic("x", 22.dp, Color.White) }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { T("الأحدث ▾", 16.sp, 700, Color.White) }
                if (sel.isNotEmpty()) T("إرسال", 15.sp, 800, Color(0xFF3797F0), Modifier.tap { onDone(sel.toList()) }.padding(4.dp)) else Spacer(Modifier.size(32.dp))
            }
            if (!ok) Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                T("اسمح بالوصول إلى الصور والفيديوهات", 15.sp, 600, Color.White)
                Spacer(Modifier.height(14.dp))
                Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF0095F6)).tap { perm.launch(galleryPerms()) }.padding(horizontal = 22.dp, vertical = 11.dp)) { T("سماح بالكل", 15.sp, 700, Color.White) }
            } else if (items.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T("لا توجد وسائط", 14.sp, 400, pal.m) }
            else LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(items, key = { it.uri.toString() }) { g ->
                    val n = sel.indexOf(g.uri)
                    Box(Modifier.aspectRatio(1f).tap { if (n >= 0) sel.remove(g.uri) else if (sel.size < 10) sel.add(g.uri) }) {
                        GThumb(g, Modifier.fillMaxSize())
                        if (g.video) T("%d:%02d".format(g.dur / 60000, (g.dur / 1000) % 60), 12.sp, 700, Color.White, Modifier.align(Alignment.BottomStart).padding(6.dp))
                        Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp).clip(CircleShape).background(if (n >= 0) Color(0xFF0095F6) else Color(0x44000000)).border(1.5.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) {
                            if (n >= 0) T("${n + 1}", 12.sp, 800, Color.White)
                        }
                    }
                }
            }
        }
    }
}

/** Simple voice recorder. */
class VoiceRec {
    private var rec: MediaRecorder? = null
    var file: File? = null
    fun start(): Boolean = try {
        val f = File(Store.ctx.filesDir, "voice_${System.nanoTime()}.m4a")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(Store.ctx) else @Suppress("DEPRECATION") MediaRecorder()
        r.setAudioSource(MediaRecorder.AudioSource.MIC); r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setAudioEncodingBitRate(32000); r.setAudioSamplingRate(16000); r.setOutputFile(f.absolutePath); r.prepare(); r.start()
        rec = r; file = f; true
    } catch (_: Throwable) { rec?.release(); rec = null; false }
    fun amp(): Int = try { rec?.maxAmplitude ?: 0 } catch (_: Throwable) { 0 }
    fun stop(): File? { val f = file; try { rec?.stop() } catch (_: Throwable) { file?.delete(); file = null } ; try { rec?.release() } catch (_: Throwable) {}; rec = null; return if (file != null) f else null }
    fun cancel() { try { rec?.stop() } catch (_: Throwable) {}; try { rec?.release() } catch (_: Throwable) {}; rec = null; file?.delete(); file = null }
}

@Composable
fun VoiceBar(onCancel: () -> Unit, onSend: (String) -> Unit) {
    val ctx = LocalContext.current
    val rec = remember { VoiceRec() }
    var started by remember { mutableStateOf(false) }
    var secs by remember { mutableIntStateOf(0) }
    val bars = remember { mutableStateListOf<Int>() }
    LaunchedEffect(Unit) { started = rec.start(); if (!started) { Store.toast("تعذّر بدء التسجيل"); onCancel() } }
    LaunchedEffect(started) { var t = 0; while (started) { delay(100); bars.add(rec.amp()); if (bars.size > 40) bars.removeAt(0); t++; secs = t / 10 } }
    DisposableEffect(Unit) { onDispose { rec.cancel() } }
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp)) {
        T("قم بالتمرير لليسار للإلغاء أو قفل التحرير للإرسال", 12.sp, 400, pal.m, Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.dp))
        Row(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(26.dp)).background(Color(0xFF262626)).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(34.dp).tap { rec.cancel(); onCancel() }, contentAlignment = Alignment.Center) { Ic("trash", 22.dp, Color.White) }
            Row(Modifier.weight(1f).height(30.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                bars.forEach { a -> Box(Modifier.width(3.dp).height((4 + a / 1200).coerceAtMost(26).dp).clip(CircleShape).background(Color.White)) }
            }
            T("%d:%02d".format(secs / 60, secs % 60), 14.sp, 600, Color.White)
            Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF0095F6)).tap { val f = rec.stop(); if (f != null && secs >= 1) onSend("a:" + f.absolutePath) else { rec.cancel(); onCancel() } }, contentAlignment = Alignment.Center) { Ic("send", 20.dp, Color.White) }
        }
    }
}

object VoicePlayer { var mp: MediaPlayer? = null; var cur by mutableStateOf("") }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VoiceBubble(m: Msg, onLong: () -> Unit) {
    val path = m.img.removePrefix("a:")
    val dur = remember(path) { try { val r = android.media.MediaMetadataRetriever(); r.setDataSource(path); val d = (r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000; r.release(); d.toInt() } catch (_: Throwable) { 0 } }
    val playing = VoicePlayer.cur == m.id
    var pos by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) { while (VoicePlayer.cur == m.id) { val p = VoicePlayer.mp; pos = if (p != null && p.duration > 0) p.currentPosition / p.duration.toFloat() else 0f; delay(100) }; pos = 0f }
    val seed = remember(m.id) { m.id.hashCode() }
    Row(Modifier.clip(RoundedCornerShape(22.dp)).background(if (m.me) Color(0xFF3797F0) else Color(0xFF262626)).combinedClickable(onClick = {}, onLongClick = onLong).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(Color(0x33FFFFFF)).tap {
            if (VoicePlayer.cur == m.id) { try { VoicePlayer.mp?.release() } catch (_: Throwable) {}; VoicePlayer.mp = null; VoicePlayer.cur = "" }
            else try {
                try { VoicePlayer.mp?.release() } catch (_: Throwable) {}
                val p = MediaPlayer(); p.setDataSource(path); p.prepare(); p.setOnCompletionListener { try { it.release() } catch (_: Throwable) {}; VoicePlayer.mp = null; VoicePlayer.cur = "" }; p.start()
                VoicePlayer.mp = p; VoicePlayer.cur = m.id
            } catch (_: Throwable) { Store.toast("تعذّر تشغيل الرسالة الصوتية") }
        }, contentAlignment = Alignment.Center) { if (playing) Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { repeat(2) { Box(Modifier.size(3.dp, 12.dp).background(Color.White)) } } else Ic("play", 16.dp, Color.White, filled = true) }
        Row(Modifier.height(28.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (i in 0 until 26) { val h = 6 + ((seed * (i + 7) * 31) and 0x7fffffff) % 18; Box(Modifier.width(3.dp).height(h.dp).clip(CircleShape).background(Color.White.copy(alpha = if (i / 26f <= pos && playing) 1f else 0.55f))) }
        }
        T("%d:%02d".format(dur / 60, dur % 60), 12.sp, 600, Color.White)
    }
}

// ---------- money request card ----------
@Composable
fun RequestCard(m: Msg, p: Person) {
    val parts = m.text.split("|")
    val amt = parts.getOrNull(1)?.toLongOrNull() ?: 0L
    val state = parts.getOrNull(2) ?: "p"
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = if (m.me) Arrangement.End else Arrangement.Start) {
        Column(Modifier.widthIn(max = 290.dp).clip(RoundedCornerShape(22.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF2B1B4E), Color(0xFF7A2A5A)))).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Avatar(if (m.me) Store.m().avatar else p.av, 36.dp)
                Column { T("طلب أموال", 12.sp, 500, Color(0xCCFFFFFF)); T(if (m.me) Store.m().name else p.first, 14.sp, 700, Color.White, tr = false, maxLines = 1) }
            }
            T(iqd(amt), 26.sp, 800, Color(0xFFE9C98E), tr = false)
            when {
                state == "a" -> T("✅ تمت الموافقة", 13.sp, 600, Color(0xFF4ADE80))
                state == "d" -> T("❌ تم الرفض", 13.sp, 600, Color(0xFFF87171))
                m.me -> T("بانتظار الموافقة...", 13.sp, 500, Color(0xCCFFFFFF))
                else -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color.White).tap {
                        if (!busy) { busy = true; scope.launch { val e = Wallet.payRequest(p.id, amt); busy = false; if (e != null) Store.toast(e) else { m.text = "\u0001REQ|$amt|a"; Store.save(); Store.send(p.id, "✅ تمت الموافقة على طلب ${iqd(amt)}") } } }
                    }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) { T(if (busy) "..." else "موافقة", 14.sp, 700, Color(0xFF2B1B4E)) }
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color(0x33FFFFFF)).tap { m.text = "\u0001REQ|$amt|d"; Store.save(); Store.send(p.id, "❌ تم رفض الطلب") }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) { T("رفض", 14.sp, 700, Color.White) }
                }
            }
        }
    }
}

// ---------- links ----------
private val URL_RE = Regex("(https?://[^\\s]+|www\\.[^\\s]+)", RegexOption.IGNORE_CASE)

class Verdict(val level: Int, val note: String)   // 0 safe, 1 unknown, 2 danger

fun linkVerdict(raw: String): Verdict {
    val url = if (raw.startsWith("http", true)) raw else "http://$raw"
    val host = try { android.net.Uri.parse(url).host?.lowercase() ?: "" } catch (_: Throwable) { "" }
    if (host.isEmpty()) return Verdict(2, "رابط غير صالح")
    val trusted = listOf("google.com", "youtube.com", "youtu.be", "facebook.com", "instagram.com", "wikipedia.org", "github.com", "whatsapp.com", "apple.com", "microsoft.com", "x.com", "twitter.com", "tiktok.com", "snapchat.com", "t.me", "telegram.org", "linkedin.com", "amazon.com")
    if (trusted.any { host == it || host.endsWith(".$it") }) return Verdict(0, "موقع معروف وآمن")
    val flags = ArrayList<String>()
    if (Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(host)) flags.add("يستخدم عنوان IP بدل اسم موقع")
    if (host.contains("xn--")) flags.add("اسم موقع مموّه")
    if (host in listOf("bit.ly", "tinyurl.com", "cutt.ly", "is.gd", "rb.gy", "shorturl.at", "t.ly")) flags.add("رابط مختصر يخفي الوجهة")
    if (host.substringAfterLast('.') in listOf("xyz", "top", "click", "tk", "ml", "ga", "cf", "gq", "zip", "mov", "work", "support", "icu", "buzz")) flags.add("نطاق يُستخدم كثيراً بالاحتيال")
    if (host.count { it == '-' } >= 3 || host.count { it == '.' } >= 4) flags.add("اسم موقع مشبوه")
    val brands = listOf("facebook", "instagram", "google", "paypal", "whatsapp", "apple", "microsoft", "bank", "visa", "mastercard", "superqi", "zaincash")
    if (brands.any { host.contains(it) }) flags.add("ينتحل اسم علامة معروفة")
    val bait = listOf("login", "verify", "secure", "account", "password", "otp", "gift", "free", "prize", "claim", "wallet")
    if (bait.any { (host + url.substringAfter(host)).lowercase().contains(it) } && flags.isNotEmpty()) flags.add("يطلب معلومات حساسة")
    if (url.startsWith("http://", true) && flags.isNotEmpty()) flags.add("اتصال غير مشفّر")
    return if (flags.isNotEmpty()) Verdict(2, flags.joinToString(" • ")) else Verdict(1, "لم نرصد مخاطر، لكن الموقع غير موثّق")
}

@Composable
fun LinkText(text: String, color: Color = Color(0xFFF5F5F5)) {
    val ms = URL_RE.findAll(text).toList()
    var open by remember { mutableStateOf<String?>(null) }
    if (ms.isEmpty()) { T(text, 15.sp, 500, color, tr = false); return }
    val ann = androidx.compose.ui.text.buildAnnotatedString {
        var i = 0
        ms.forEach { r ->
            append(text.substring(i, r.range.first))
            pushStringAnnotation("URL", r.value)
            pushStyle(androidx.compose.ui.text.SpanStyle(color = Color(0xFF8AB4F8), textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)); append(r.value); pop(); pop()
            i = r.range.last + 1
        }
        append(text.substring(i))
    }
    @Suppress("DEPRECATION")
    androidx.compose.foundation.text.ClickableText(ann, style = androidx.compose.ui.text.TextStyle(fontFamily = Cairo, fontSize = 15.sp, color = color, lineHeight = 22.sp)) { off ->
        ann.getStringAnnotations("URL", off, off).firstOrNull()?.let { open = it.item }
    }
    open?.let { u ->
        val v = remember(u) { linkVerdict(u) }
        androidx.compose.ui.window.Dialog({ open = null }) {
            Column(Modifier.clip(RoundedCornerShape(20.dp)).background(pal.s1).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(when (v.level) { 0 -> Color(0xFF22C55E); 1 -> Color(0xFFEAB308); else -> Color(0xFFEF4444) }))
                    T(when (v.level) { 0 -> "رابط آمن"; 1 -> "رابط غير موثّق"; else -> "رابط غير آمن" }, 16.sp, 800, when (v.level) { 0 -> Color(0xFF22C55E); 1 -> Color(0xFFEAB308); else -> Color(0xFFEF4444) })
                }
                T(v.note, 13.sp, 500, pal.m)
                T(u, 13.sp, 400, Color(0xFF8AB4F8), maxLines = 3, tr = false)
                val ctx = LocalContext.current
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn("فتح", { open = null; try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(if (u.startsWith("http", true)) u else "https://$u")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) {} }, Modifier.weight(1f), if (v.level == 2) "s" else "b", small = true)
                    Btn("نسخ الرابط", { (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("url", u)); Store.toast("تم نسخ الرابط"); open = null }, Modifier.weight(1f), "s", small = true)
                }
            }
        }
    }
}
