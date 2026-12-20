package com.jusoor.app

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material3.Text
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// ---------- overlays (text / stickers on story or reel) ----------
class Ov(val kind: String, val txt: String, x: Float = 0.5f, y: Float = 0.5f, val color: Long = 0xFFFFFFFF) {
    var x by mutableFloatStateOf(x)
    var y by mutableFloatStateOf(y)
}

fun encOv(l: List<Ov>) = l.joinToString("\u0002") { "${it.kind}|${it.x}|${it.y}|${it.color}|${it.txt.replace('\n', ' ').replace("\u0002", "")}" }
fun decOv(s: String): List<Ov> = if (s.isBlank()) emptyList() else s.split("\u0002").mapNotNull { r ->
    val p = r.split("|", limit = 5); if (p.size < 5) null else Ov(p[0], p[4], p[1].toFloatOrNull() ?: .5f, p[2].toFloatOrNull() ?: .5f, p[3].toLongOrNull() ?: 0xFFFFFFFF)
}

class SEntry(val media: String, val filter: Int, val ovs: List<Ov>)

fun myStories(): List<SEntry> = (Store.m().extra["story"] ?: "").split("\n").filter { it.isNotBlank() }.map { l ->
    val p = l.split("\u0001"); SEntry(p.getOrElse(0) { "s1" }, p.getOrElse(1) { "0" }.toIntOrNull() ?: 0, decOv(p.getOrElse(2) { "" }))
}

private val BGS = listOf(
    listOf(Color(0xFF8A3FF0), Color(0xFF3B8CF5)), listOf(Color(0xFFF58529), Color(0xFFDD2A7B)), listOf(Color(0xFF11998E), Color(0xFF38EF7D)),
    listOf(Color(0xFF232526), Color(0xFF414345)), listOf(Color(0xFFFF512F), Color(0xFFF09819)),
)

@Composable
fun StoryMedia(key: String, modifier: Modifier = Modifier, filter: Int = 0) {
    if (key.startsWith("bg:")) Box(modifier.background(Brush.linearGradient(BGS[(key.removePrefix("bg:").toIntOrNull() ?: 0).coerceIn(0, BGS.size - 1)])))
    else Photo(key, modifier, filter = postFilter(filter, 1f, 1f, 1f))
}

@Composable
fun OvLayer(list: List<Ov>, editable: Boolean, onRemove: (Ov) -> Unit = {}) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
        list.forEach { o ->
            val m = Modifier.layout { mm, c ->
                val pl = mm.measure(c.copy(minWidth = 0, minHeight = 0))
                layout(c.maxWidth, c.maxHeight) { pl.place((o.x * w - pl.width / 2f).roundToInt(), (o.y * h - pl.height / 2f).roundToInt()) }
            }
            val g = if (editable) Modifier.pointerInput(o) { detectDragGestures { ch, d -> ch.consume(); o.x = (o.x + d.x / w).coerceIn(0.05f, 0.95f); o.y = (o.y + d.y / h).coerceIn(0.05f, 0.95f) } }
                .pointerInput(o) { detectTapGestures(onLongPress = { onRemove(o) }) } else Modifier
            if (o.kind == "s") Text(o.txt, fontSize = 64.sp, modifier = m.then(g))
            else Box(m.then(g).widthIn(max = 280.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x66000000)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                T(o.txt, 26.sp, 800, Color(o.color), align = TextAlign.Center, lh = 1.3f)
            }
        }
    }
}

fun fixCaptured(f: java.io.File, mirror: Boolean): String? {
    return try {
        val b = android.graphics.BitmapFactory.decodeFile(f.absolutePath, android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }) ?: return null
        val ori = android.media.ExifInterface(f.absolutePath).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)
        val m = android.graphics.Matrix()
        when (ori) { 6 -> m.postRotate(90f); 3 -> m.postRotate(180f); 8 -> m.postRotate(270f) }
        if (mirror) m.postScale(-1f, 1f)
        val r = android.graphics.Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
        f.delete(); saveBitmapImage(r, 1600)
    } catch (_: Throwable) { null }
}

private val STICKERS = listOf("😍", "🔥", "😂", "❤️", "👏", "🙌", "😎", "🥹", "✨", "🎉", "🇮🇶", "📸", "☕", "🌙", "💯", "😭", "🤍", "👑", "🌹", "🕌")
private val SONGS = listOf("ليالي بغداد — موسيقى هادئة", "دجلة — لحن شرقي", "Chill Vibes — Lo-fi", "Summer Drive — Pop", "Arabic Beats — Remix", "صوت المطر — أجواء")
private val TCOL = listOf(0xFFFFFFFFL, 0xFFFFD60AL, 0xFFFF453AL, 0xFF30D158L, 0xFF0A84FFL, 0xFFBF5AF2L)

// ---------- main create flow ----------
@Composable
fun CreateScreen(start: String) {
    val a = Store.m()
    var mode by remember { mutableStateOf(start) }
    var stage by remember { mutableStateOf(if (start == "story") "cam" else "pick") }
    var media by remember { mutableStateOf("") }
    val ovs = remember { mutableStateListOf<Ov>() }
    var filter by remember { mutableIntStateOf(0) }
    var music by remember { mutableStateOf("") }
    var cc by remember { mutableStateOf(false) }
    var cap by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    fun gotoMedia(m: String) {
        if (mode == "post") { Store.back(); Store.go("newpost", m) }
        else { media = m; ovs.clear(); filter = 0; music = ""; cc = false; cap = ""; stage = "edit" }
    }
    val pickG = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { us ->
        if (us.isNotEmpty()) { busy = true; Store.scope.launch(Dispatchers.IO) { val r = us.mapNotNull { saveUriMedia(it) }; withContext(Dispatchers.Main) { busy = false; if (r.isNotEmpty()) gotoMedia(if (mode == "post") r.joinToString("|") else r.first()) } } }
    }
    val openGallery = { pickG.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }
    fun setMode(m: String) { mode = m; stage = if (m == "story") "cam" else "pick" }

    BackHandler(stage == "final") { stage = "edit" }
    BackHandler(stage == "edit") { stage = if (media.startsWith("bg:")) "cam" else if (mode == "story") "cam" else "pick" }

    fun publishStory() {
        val e = listOf(media, filter.toString(), encOv(ovs)).joinToString("\u0001")
        val c = a.extra["story"]; a.extra["story"] = if (c.isNullOrEmpty()) e else "$c\n$e"; Store.save()
        Store.tab("home"); Store.toast("تمت إضافة قصتك ✨")
    }
    fun publishReel() {
        val id = "r${System.currentTimeMillis()}"
        val c = (cap.ifBlank { "ريلز جديد" } + if (music.isNotEmpty()) "\n♪ ${music.substringBefore(" —")}" else "")
        a.posts.add(0, Post(id, "me", media, c, "", 0, "الآن", "ريلز", 0, 1.7f, emptyList(), filter, 1f, 1f, 1f))
        if (ovs.isNotEmpty()) a.extra["ov_$id"] = encOv(ovs)
        Store.save(); Store.tab("reels"); Store.toast("تم نشر الريلز 🎬")
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when (stage) {
            "pick" -> PickStage(mode, busy, openGallery, { stage = "cam" }, { sel -> gotoMedia(sel) }, ::setMode)
            "cam" -> CameraStage(mode, { m -> gotoMedia(m) }, openGallery, { media = "bg:0"; ovs.clear(); filter = 0; stage = "edit" }, ::setMode)
            "edit" -> EditStage(mode, media, ovs, filter, { filter = it }, music, { music = it }, cc, { cc = it },
                onClose = { stage = if (mode == "story") "cam" else "pick" },
                onNext = { if (mode == "story") publishStory() else stage = "final" })
            else -> FinalStage(media, filter, cap, { cap = it }, music, ::publishReel) { stage = "edit" }
        }
    }
}

@Composable
private fun ModePill(mode: String, onMode: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.clip(CircleShape).background(Color(0xCC2A2A2E)).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf("post" to "منشور", "story" to "قصة", "reel" to "ريلز").forEach { (k, n) ->
            Box(Modifier.clip(CircleShape).background(if (mode == k) Color(0x33FFFFFF) else Color.Transparent).pressScale({ onMode(k) }, 0.94f).padding(horizontal = 18.dp, vertical = 8.dp)) {
                T(n, 17.sp, if (mode == k) 800 else 500, if (mode == k) Color.White else Color(0x99FFFFFF), lh = 1.2f)
            }
        }
    }
}

// ---------- gallery picker ----------
@Composable
private fun PickStage(mode: String, busy: Boolean, openGallery: () -> Unit, openCam: () -> Unit, onNext: (String) -> Unit, onMode: (String) -> Unit) {
    val sel = remember { mutableStateListOf<String>() }
    var multi by remember { mutableStateOf(false) }
    val title = when (mode) { "reel" -> "مقطع ريلز جديد"; else -> "منشور جديد" }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn("x", { Store.back() }, 30.dp, Color.White)
                T(title, 22.sp, 800, Color.White, Modifier.weight(1f), align = TextAlign.Center)
                if (sel.isNotEmpty()) Btn("التالي", { onNext(if (mode == "post") sel.joinToString("|") else sel.first()) }, style = "b", small = true) else Spacer(Modifier.width(40.dp))
            }
            if (mode == "reel") Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("pinned" to "مسودات", "copy" to "القوالب").forEach { (ic, n) ->
                    Row(Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFF26262A)).pressScale({ Store.toast(if (n == "مسودات") "لا توجد مسودات" else "القوالب قريباً") }, 0.95f).padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        T(n, 17.sp, 700, Color.White, lh = 1.2f); Ic(ic, 24.dp, Color.White) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                T("الأحدث", 20.sp, 800, Color.White, lh = 1.2f); Ic("chevL", 18.dp, Color.White, modifier = Modifier.padding(start = 4.dp))
                Spacer(Modifier.weight(1f))
                if (mode == "post") Row(Modifier.clip(CircleShape).background(if (multi) Color(0xFF0095F6) else Color(0xFF26262A)).pressScale({ multi = !multi; if (!multi && sel.size > 1) { val f = sel.first(); sel.clear(); sel.add(f) } }, 0.95f).padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { T("تحديد", 16.sp, 700, Color.White, lh = 1.2f); Ic("copy", 20.dp, Color.White) }
            }
            LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp), contentPadding = PaddingValues(bottom = 110.dp)) {
                item { Box(Modifier.aspectRatio(0.8f).background(Color(0xFF1B1B1F)).pressScale(openCam, 0.97f), contentAlignment = Alignment.Center) { Ic("camera", 40.dp, Color.White) } }
                item { Box(Modifier.aspectRatio(0.8f).background(Color(0xFF1B1B1F)).pressScale(openGallery, 0.97f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Ic("image", 36.dp, Color.White); T(if (busy) "جارٍ التحضير..." else "من المعرض", 13.sp, 600, Color.White, Modifier.padding(top = 6.dp)) } } }
                items(Imgs.scenes) { s ->
                    val i = sel.indexOf(s)
                    Box(Modifier.aspectRatio(0.8f).pressScale({
                        if (multi) { if (i >= 0) sel.remove(s) else if (sel.size < 10) sel.add(s) } else { sel.clear(); sel.add(s) }
                    }, 0.97f)) {
                        Photo(s, Modifier.fillMaxSize())
                        if (i >= 0) {
                            Box(Modifier.fillMaxSize().background(Color(0x44FFFFFF)))
                            Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(26.dp).clip(CircleShape).background(Color(0xFF0095F6)).border(1.5.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) {
                                if (multi) T("${i + 1}", 13.sp, 800, Color.White, lh = 1f) else Ic("check", 15.dp, Color.White, sw = 3f) }
                        } else if (multi) Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(26.dp).clip(CircleShape).border(1.5.dp, Color.White, CircleShape))
                    }
                }
            }
        }
        ModePill(mode, onMode, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 22.dp))
    }
}

// ---------- live camera ----------
@Composable
private fun CameraStage(mode: String, onShot: (String) -> Unit, onGallery: () -> Unit, onTextStory: () -> Unit, onMode: (String) -> Unit) {
    val ctx = LocalContext.current
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val req = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) req.launch(Manifest.permission.CAMERA) }
    var front by remember { mutableStateOf(false) }
    var flash by remember { mutableStateOf(false) }
    var shooting by remember { mutableStateOf(false) }
    val capture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }
    val pv = remember { PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    DisposableEffect(granted, front) {
        var prov: ProcessCameraProvider? = null
        if (granted) {
            val f = ProcessCameraProvider.getInstance(ctx)
            f.addListener({
                try {
                    val p = f.get(); prov = p
                    val prev = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                    p.unbindAll()
                    p.bindToLifecycle(owner, if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA, prev, capture)
                } catch (_: Throwable) { Store.toast("تعذّر تشغيل الكاميرا") }
            }, ContextCompat.getMainExecutor(ctx))
        }
        onDispose { try { prov?.unbindAll() } catch (_: Throwable) {} }
    }
    LaunchedEffect(flash) { capture.flashMode = if (flash) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF }
    fun shoot() {
        if (shooting || !granted) return
        shooting = true
        val file = java.io.File(ctx.filesDir, "cam_${System.currentTimeMillis()}.jpg")
        capture.takePicture(ImageCapture.OutputFileOptions.Builder(file).build(), ContextCompat.getMainExecutor(ctx), object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(r: ImageCapture.OutputFileResults) {
                Store.scope.launch(Dispatchers.IO) { val k = fixCaptured(file, front); withContext(Dispatchers.Main) { shooting = false; if (k != null) onShot(k) else Store.toast("تعذّر حفظ الصورة") } }
            }
            override fun onError(e: ImageCaptureException) { shooting = false; Store.toast("تعذّر التقاط الصورة") }
        })
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 4.dp).clip(RoundedCornerShape(26.dp)).background(Color(0xFF111113))) {
            if (granted) AndroidView({ pv }, Modifier.fillMaxSize())
            else Column(Modifier.align(Alignment.Center).padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Ic("camera", 44.dp, Color.White); T("نحتاج إذن الكاميرا للتصوير", 16.sp, 600, Color.White, Modifier.padding(vertical = 14.dp), align = TextAlign.Center)
                Btn("السماح بالكاميرا", { req.launch(Manifest.permission.CAMERA) }, style = "b", small = true)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn("x", { Store.back() }, 30.dp, Color.White)
                Spacer(Modifier.weight(1f))
                IconBtn("zap", { flash = !flash }, 26.dp, if (flash) Color(0xFFFFD60A) else Color.White, flash)
                Spacer(Modifier.weight(1f))
                IconBtn("gear", { Store.go("setgroup", "privacy") }, 26.dp, Color.White)
            }
            Column(Modifier.align(Alignment.CenterStart).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                listOf(Triple("textT", "إنشاء", { onTextStory() }), Triple("infinity", "Boomerang", { Store.toast("بومرانغ غير متوفر بعد") }), Triple("star", "التأثيرات", { Store.toast("اختر الفلاتر بعد التقاط الصورة") })).forEach { (ic, n, f) ->
                    Row(Modifier.pressScale(f, 0.94f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (ic == "textT") Box(Modifier.width(30.dp), contentAlignment = Alignment.Center) { T("Aa", 22.sp, 800, Color.White, lh = 1.1f) } else Ic(ic, 30.dp, Color.White)
                        T(n, 17.sp, 700, Color.White, lh = 1.2f)
                    }
                }
            }
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp).size(86.dp).clip(CircleShape).border(5.dp, Color.White, CircleShape).padding(7.dp).clip(CircleShape).background(if (shooting) Color(0xFFCCCCCC) else Color.White).pressScale({ shoot() }, 0.9f))
            Box(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 34.dp).size(54.dp).clip(RoundedCornerShape(12.dp)).border(2.dp, Color.White, RoundedCornerShape(12.dp)).pressScale(onGallery, 0.92f)) { Photo("s3", Modifier.fillMaxSize()) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp).navigationBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).pressScale({ front = !front }, 0.85f), contentAlignment = Alignment.Center) { Ic("flip", 30.dp, Color.White) }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { ModePill(mode, onMode) }
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).border(2.dp, Color.White, RoundedCornerShape(10.dp)).pressScale(onGallery, 0.9f)) { Avatar(Store.m().avatar, 42.dp) }
        }
    }
}

// ---------- editor (story + reel) ----------
@Composable
private fun EditStage(
    mode: String, media: String, ovs: androidx.compose.runtime.snapshots.SnapshotStateList<Ov>,
    filter: Int, setFilter: (Int) -> Unit, music: String, setMusic: (String) -> Unit, cc: Boolean, setCc: (Boolean) -> Unit,
    onClose: () -> Unit, onNext: () -> Unit,
) {
    var panel by remember { mutableStateOf("") }
    var typed by remember { mutableStateOf("") }
    var tcol by remember { mutableIntStateOf(0) }
    var bgIdx by remember { mutableIntStateOf(media.removePrefix("bg:").toIntOrNull() ?: 0) }
    val m = if (media.startsWith("bg:")) "bg:$bgIdx" else media
    val reel = mode == "reel"
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 4.dp).clip(RoundedCornerShape(26.dp)).background(Color(0xFF1C1C1F))) {
            StoryMedia(m, Modifier.fillMaxSize(), filter)
            Box(Modifier.fillMaxWidth().height(120.dp).background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent))))
            OvLayer(ovs, true) { ovs.remove(it); Store.toast("تم حذف العنصر") }
            Box(Modifier.align(Alignment.TopEnd).padding(10.dp).size(46.dp).clip(CircleShape).background(Color(0x66000000)).pressScale(onClose, 0.9f), contentAlignment = Alignment.Center) { Ic("x", 26.dp, Color.White) }
            if (music.isNotEmpty()) Row(Modifier.align(Alignment.TopStart).padding(12.dp).clip(CircleShape).background(Color(0x88000000)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Ic("music", 18.dp, Color.White); T(music.substringBefore(" —"), 14.sp, 700, Color.White, maxLines = 1, lh = 1.2f) }
            if (ovs.isNotEmpty()) T("اضغط مطولاً على عنصر لحذفه", 12.sp, 500, Color(0xCCFFFFFF), Modifier.align(Alignment.TopCenter).padding(top = 66.dp))
            // tools
            val tools = listOf(
                Triple("textT", "نص") { panel = "text"; typed = "" }, Triple("smile", "ملصقات") { panel = "stick" }, Triple("star", "فلاتر") { panel = "filt" },
                Triple("music", "مقطع صوتي") { panel = "music" },
            ) + (if (reel) listOf(Triple("mic", "تعليق صوتي") { Store.toast("التسجيل الصوتي غير متوفر بعد") }, Triple("cc", if (cc) "الشروح ✓" else "شروح توضيحية") { setCc(!cc) }) else emptyList()) +
                (if (media.startsWith("bg:")) listOf(Triple("palette", "الخلفية") { bgIdx = (bgIdx + 1) % 5 }) else emptyList())
            if (panel.isEmpty()) {
                val tile: @Composable (Triple<String, String, () -> Unit>, Modifier) -> Unit = { t, mod ->
                    Column(mod.pressScale(t.third, 0.93f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(width = 62.dp, height = 50.dp).clip(RoundedCornerShape(14.dp)).background(Color(0x99222226)), contentAlignment = Alignment.Center) {
                            if (t.first == "textT") T("Aa", 21.sp, 800, Color.White, lh = 1.1f) else Ic(t.first, 25.dp, Color.White) }
                        T(t.second, 12.sp, 600, Color.White, Modifier.padding(top = 4.dp), maxLines = 2, align = TextAlign.Center, lh = 1.2f)
                    }
                }
                if (tools.size <= 5) Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp)) { tools.forEach { tile(it, Modifier.weight(1f)) } }
                else LazyRow(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp), contentPadding = PaddingValues(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(tools) { tile(it, Modifier.width(72.dp)) } }
            }
            // panels
            if (panel == "stick") PanelBox("الملصقات", { panel = "" }) {
                LazyVerticalGrid(GridCells.Fixed(5), Modifier.height(230.dp)) { items(STICKERS) { s -> Box(Modifier.aspectRatio(1f).pressScale({ ovs.add(Ov("s", s, 0.5f, 0.45f)); panel = "" }, 0.85f), contentAlignment = Alignment.Center) { Text(s, fontSize = 36.sp) } } }
            }
            if (panel == "filt") PanelBox("الفلاتر", { panel = "" }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
                    items(FILTERS.size) { i -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.pressScale({ setFilter(i) }, 0.92f)) {
                        StoryMedia(m, Modifier.size(76.dp).clip(RoundedCornerShape(14.dp)).border(if (filter == i) 2.dp else 0.dp, Color.White, RoundedCornerShape(14.dp)), i)
                        T(FILTERS[i], 13.sp, if (filter == i) 800 else 500, Color.White, Modifier.padding(top = 4.dp), lh = 1.2f) } }
                }
            }
            if (panel == "music") PanelBox("اختر مقطعاً صوتياً", { panel = "" }) {
                Column(Modifier.height(260.dp).verticalScroll(rememberScrollState())) {
                    SONGS.forEach { s -> Row(Modifier.fillMaxWidth().pressScale({ setMusic(s); panel = "" }, 0.98f).padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF333338)), contentAlignment = Alignment.Center) { Ic("music", 22.dp, Color.White) }
                        T(s, 15.sp, 600, Color.White, Modifier.weight(1f), lh = 1.3f); if (music == s) Ic("check", 20.dp, Color(0xFF0095F6)) } }
                    if (music.isNotEmpty()) Btn("إزالة المقطع", { setMusic(""); panel = "" }, Modifier.fillMaxWidth().padding(top = 6.dp), "s", small = true)
                }
            }
            if (panel == "text") Box(Modifier.fillMaxSize().background(Color(0xCC000000)).tap { }) {
                Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.pressScale({ panel = "" }, 0.9f).padding(10.dp)) { T("إلغاء", 17.sp, 700, Color.White) }
                    Box(Modifier.pressScale({ if (typed.isNotBlank()) ovs.add(Ov("t", typed.trim(), 0.5f, 0.45f, TCOL[tcol])); panel = "" }, 0.9f).padding(10.dp)) { T("تم", 18.sp, 800, Color(0xFF0095F6)) }
                }
                Box(Modifier.align(Alignment.Center).padding(24.dp)) {
                    if (typed.isEmpty()) T("اكتب شيئاً...", 28.sp, 700, Color(0x88FFFFFF), Modifier.align(Alignment.Center))
                    BasicTextField(typed, { typed = it }, Modifier.fillMaxWidth(), textStyle = TextStyle(fontFamily = Cairo, fontSize = 28.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, color = Color(TCOL[tcol]), textAlign = TextAlign.Center), cursorBrush = SolidColor(Color.White))
                }
                Row(Modifier.align(Alignment.BottomCenter).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    TCOL.forEachIndexed { i, c -> Box(Modifier.size(if (i == tcol) 38.dp else 30.dp).clip(CircleShape).background(Color(c)).border(2.dp, Color.White, CircleShape).pressScale({ tcol = i }, 0.85f)) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (reel) Box(Modifier.clip(CircleShape).background(Color(0xFF26262A)).pressScale({ panel = "filt" }, 0.95f).padding(horizontal = 26.dp, vertical = 16.dp)) { T("تعديل الفيديو", 17.sp, 800, Color.White, lh = 1.2f) }
            Spacer(Modifier.weight(1f))
            Row(Modifier.then(if (reel) Modifier else Modifier.fillMaxWidth()).clip(CircleShape).background(Color(0xFF4F5BFF)).pressScale(onNext, 0.95f).padding(horizontal = 28.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                T(if (reel) "التالي" else "مشاركة في قصتك", 18.sp, 800, Color.White, lh = 1.2f); Spacer(Modifier.width(8.dp)); Ic("arrowL", 20.dp, Color.White) }
        }
    }
}

@Composable
private fun BoxScope.PanelBox(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(Color(0xF2161618)).tap { }.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { T(title, 18.sp, 800, Color.White, Modifier.weight(1f)); IconBtn("x", onClose, 24.dp, Color.White) }
        content()
    }
}

// ---------- reel caption + share ----------
@Composable
private fun FinalStage(media: String, filter: Int, cap: String, setCap: (String) -> Unit, music: String, onShare: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn("chevR", onBack, 28.dp, Color.White)
            T("ريلز جديد", 21.sp, 800, Color.White, Modifier.weight(1f).padding(horizontal = 6.dp))
        }
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StoryMedia(media, Modifier.width(110.dp).height(170.dp).clip(RoundedCornerShape(14.dp)), filter)
            Box(Modifier.weight(1f).height(170.dp)) {
                if (cap.isEmpty()) T("اكتب وصفاً لريلزك... #هاشتاغ", 16.sp, 400, Color(0x99FFFFFF))
                BasicTextField(cap, setCap, Modifier.fillMaxSize(), textStyle = TextStyle(fontFamily = Cairo, fontSize = 16.sp, color = Color.White), cursorBrush = SolidColor(Color.White))
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x22FFFFFF)))
        if (music.isNotEmpty()) Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Ic("music", 22.dp, Color.White); T(music, 15.sp, 600, Color.White) }
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Ic("globe", 22.dp, Color.White); T("سيظهر الريلز في تبويب الريلز وبملفك الشخصي", 14.sp, 400, Color(0xCCFFFFFF), lh = 1.4f) }
        Spacer(Modifier.weight(1f))
        Btn("مشاركة", onShare, Modifier.fillMaxWidth().padding(16.dp), "b")
    }
}
