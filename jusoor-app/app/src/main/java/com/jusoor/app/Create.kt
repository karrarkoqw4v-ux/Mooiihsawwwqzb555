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
import androidx.compose.ui.draw.rotate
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

class SEntry(val media: String, val filter: Int, val ovs: List<Ov>, val raw: String = "", val ts: Long = System.currentTimeMillis())

fun myStories(): List<SEntry> = activeStories()

private val BGS = listOf(
    listOf(Color(0xFF8A3FF0), Color(0xFF3B8CF5)), listOf(Color(0xFFF58529), Color(0xFFDD2A7B)), listOf(Color(0xFF11998E), Color(0xFF38EF7D)),
    listOf(Color(0xFF232526), Color(0xFF414345)), listOf(Color(0xFFFF512F), Color(0xFFF09819)), listOf(Color(0xFF0F2027), Color(0xFF2C5364)),
    listOf(Color(0xFFEE0979), Color(0xFFFF6A00)), listOf(Color(0xFF4568DC), Color(0xFFB06AB3)), listOf(Color(0xFF134E5E), Color(0xFF71B280)),
    listOf(Color(0xFFFDC830), Color(0xFFF37335)), listOf(Color(0xFF000000), Color(0xFF434343)), listOf(Color(0xFFDA22FF), Color(0xFF9733EE)),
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
            else {
                val st = o.kind.removePrefix("t").toIntOrNull() ?: 0
                val fg = if (st == 2) Color.Black else Color(o.color)
                val bgc = when (st) { 0 -> Color(0x66000000); 2 -> Color.White; else -> Color.Transparent }
                Box(m.then(g).widthIn(max = 300.dp).clip(RoundedCornerShape(12.dp)).background(bgc).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(o.txt, color = fg, fontSize = if (st == 3) 34.sp else 26.sp, fontFamily = Cairo, fontWeight = if (st == 3) androidx.compose.ui.text.font.FontWeight.Black else androidx.compose.ui.text.font.FontWeight.ExtraBold, textAlign = TextAlign.Center, lineHeight = 36.sp,
                        style = TextStyle(shadow = if (st == 1) androidx.compose.ui.graphics.Shadow(Color(0xFF000000), androidx.compose.ui.geometry.Offset(2f, 3f), 8f) else if (st == 3) androidx.compose.ui.graphics.Shadow(Color(o.color), androidx.compose.ui.geometry.Offset(0f, 0f), 24f) else null))
                }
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
        f.delete(); saveBitmapImage(r, 2600)
    } catch (_: Throwable) { null }
}

private val STICKERS = listOf("😍", "🔥", "😂", "❤️", "👏", "🙌", "😎", "🥹", "✨", "🎉", "🇮🇶", "📸", "☕", "🌙", "💯", "😭", "🤍", "👑", "🌹", "🕌")
private val SONGS = listOf("ليالي بغداد — موسيقى هادئة", "دجلة — لحن شرقي", "Chill Vibes — Lo-fi", "Summer Drive — Pop", "Arabic Beats — Remix", "صوت المطر — أجواء")
private val TCOL = listOf(0xFFFFFFFFL, 0xFFFFD60AL, 0xFFFF453AL, 0xFF30D158L, 0xFF0A84FFL, 0xFFBF5AF2L)

// ---------- main create flow ----------
@Composable
fun CreateScreen(start: String) {
    val a = Store.m()
    val textStart = start == "storytext"
    var mode by remember { mutableStateOf(if (textStart) "story" else start) }
    var stage by remember { mutableStateOf(if (textStart) "edit" else if (start == "story") "cam" else "pick") }
    val medias = remember { mutableStateListOf<String>().apply { if (textStart) add("bg:0") } }
    val filters = remember { mutableStateListOf<Int>().apply { if (textStart) add(0) } }
    val ovsL = remember { mutableStateListOf<androidx.compose.runtime.snapshots.SnapshotStateList<Ov>>().apply { if (textStart) add(mutableStateListOf()) } }
    var idx by remember { mutableIntStateOf(0) }
    var music by remember { mutableStateOf("") }
    var cc by remember { mutableStateOf(false) }
    var cap by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val opts = remember { PubOpts() }

    fun setMedia(list: List<String>) {
        medias.clear(); filters.clear(); ovsL.clear()
        list.forEach { medias.add(it); filters.add(0); ovsL.add(mutableStateListOf()) }
        idx = 0; music = ""; cc = false; cap = ""; stage = "edit"
    }
    fun gotoMedia(list: List<String>) {
        if (mode == "post") { Store.back(); Store.go("newpost", list.joinToString("|")) }
        else setMedia(if (mode == "story") list.take(1) else list.take(5))
    }
    val pickG = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(15)) { us ->
        if (us.isNotEmpty()) { busy = true; Store.scope.launch(Dispatchers.IO) { val r = us.mapNotNull { saveUriMedia(it) }; withContext(Dispatchers.Main) { busy = false; if (r.isNotEmpty()) gotoMedia(r) } } }
    }
    val addG = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { us ->
        if (us.isNotEmpty()) { busy = true; Store.scope.launch(Dispatchers.IO) { val r = us.mapNotNull { saveUriMedia(it) }; withContext(Dispatchers.Main) { busy = false; r.take(5 - medias.size).forEach { medias.add(it); filters.add(0); ovsL.add(mutableStateListOf()) } } } }
    }
    val openGallery = { pickG.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }
    fun setMode(m: String) { mode = m; stage = if (m == "story") "cam" else "pick" }

    BackHandler(stage == "final") { stage = "edit" }
    BackHandler(stage == "edit") { stage = if (mode == "story") "cam" else "pick" }

    fun publishStory() {
        val e = listOf(medias[0], filters[0].toString(), encOv(ovsL[0]), System.currentTimeMillis().toString()).joinToString("\u0001")
        val c = a.extra["story"]; a.extra["story"] = if (c.isNullOrEmpty()) e else "$c\n$e"; Store.save()
        if (Cloud.enabled) Store.scope.launch { Cloud.publishStory(medias[0], filters[0], encOv(ovsL[0])) }
        Store.tab("home"); Store.toast("تمت إضافة قصتك ✨")
    }
    fun publishReel() {
        val id = "r${System.currentTimeMillis()}"
        val c = (cap.ifBlank { "ريلز جديد" } + if (music.isNotEmpty()) "\n♪ ${music.substringBefore(" —")}" else "")
        val rp = Post(id, "me", medias.joinToString("|"), c, "", 0, "الآن", "ريلز", 0, 1.7f, emptyList(), filters[0], 1f, 1f, 1f)
        a.posts.add(0, rp)
        a.extra["fl_$id"] = filters.joinToString(",")
        a.extra["ov_$id"] = ovsL.joinToString("\u0003") { encOv(it) }
        a.extra["pm_$id"] = opts.enc()
        if (Cloud.enabled) Store.scope.launch { Cloud.publishPost(rp, mapOf("fl_$id" to a.extra["fl_$id"]!!, "ov_$id" to a.extra["ov_$id"]!!, "pm_$id" to opts.enc())) }
        Store.save(); Store.tab("reels"); Store.toast("تم نشر الريلز 🎬")
    }

    Box(Modifier.fillMaxSize().background(if (stage == "final") pal.bg else Color.Black)) {
        when (stage) {
            "pick" -> PickStage(mode, busy, openGallery, { stage = "cam" }, { sel -> gotoMedia(sel.split("|")) }, ::setMode)
            "cam" -> CameraStage(mode, { m -> gotoMedia(listOf(m)) }, openGallery, { setMedia(listOf("bg:0")) }, ::setMode)
            "edit" -> { if (medias.isNotEmpty()) EditStage(mode, medias[idx], ovsL[idx], filters[idx], { filters[idx] = it }, music, { music = it }, cc, { cc = it },
                medias, idx, { idx = it }, { if (medias.size < 5) addG.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) else Store.toast("الحد الأقصى ٥ عناصر") },
                { i -> if (medias.size > 1) { medias.removeAt(i); filters.removeAt(i); ovsL.removeAt(i); idx = idx.coerceAtMost(medias.lastIndex) } },
                textStart, { medias[idx] = it },
                onClose = { if (textStart) Store.back() else stage = if (mode == "story") "cam" else "pick" },
                onNext = { if (mode == "story") publishStory() else stage = "final" }) }
            else -> FinalStage(medias.toList(), filters.firstOrNull() ?: 0, cap, { cap = it }, music, opts, ::publishReel) { stage = "edit" }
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
                IconBtn("x", { Store.back() }, 24.dp, Color.White)
                T(title, 22.sp, 800, Color.White, Modifier.weight(1f), align = TextAlign.Center)
                if (sel.isNotEmpty()) Btn("التالي", { onNext(if (mode == "story") sel.first() else sel.joinToString("|")) }, style = "b", small = true) else Spacer(Modifier.width(40.dp))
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
                if (mode != "story") Row(Modifier.clip(CircleShape).background(if (multi) Color(0xFF0095F6) else Color(0xFF26262A)).pressScale({ multi = !multi; if (!multi && sel.size > 1) { val f = sel.first(); sel.clear(); sel.add(f) } }, 0.95f).padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { T("تحديد", 16.sp, 700, Color.White, lh = 1.2f); Ic("copy", 20.dp, Color.White) }
            }
            val (galItems, galOk, galAsk) = rememberGallery()
            val keyOf = remember { mutableStateMapOf<android.net.Uri, String>() }
            val galScope = rememberCoroutineScope()
            LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp), contentPadding = PaddingValues(bottom = 110.dp)) {
                item { Box(Modifier.aspectRatio(0.8f).background(Color(0xFF1B1B1F)).pressScale(openCam, 0.97f), contentAlignment = Alignment.Center) { Ic("camera", 40.dp, Color.White) } }
                item { Box(Modifier.aspectRatio(0.8f).background(Color(0xFF1B1B1F)).pressScale(openGallery, 0.97f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Ic("image", 36.dp, Color.White); T(if (busy) "جارٍ التحضير..." else "من المعرض", 13.sp, 600, Color.White, Modifier.padding(top = 6.dp)) } } }
                if (!galOk) item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(3) }) { Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) { T("اسمح بالوصول للصور والفيديوهات", 14.sp, 600, Color.White); Spacer(Modifier.height(10.dp)); Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF0095F6)).tap { galAsk() }.padding(horizontal = 20.dp, vertical = 10.dp)) { T("سماح بالكل", 14.sp, 700, Color.White) } } }
                items(galItems, key = { it.uri.toString() }) { g ->
                    val s = keyOf[g.uri] ?: ""
                    val i = if (s.isEmpty()) -1 else sel.indexOf(s)
                    Box(Modifier.aspectRatio(0.8f).pressScale({
                        if (i >= 0) { sel.remove(s) } else galScope.launch {
                            val k = keyOf[g.uri] ?: withContext(kotlinx.coroutines.Dispatchers.IO) { saveUriMedia(g.uri) }?.also { keyOf[g.uri] = it }
                            if (k != null) { if (!multi) sel.clear(); if (sel.size < (if (mode == "post") 15 else 5)) sel.add(k) }
                        }
                    }, 0.97f)) {
                        GThumbPublic(g, Modifier.fillMaxSize())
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
                IconBtn("x", { Store.back() }, 24.dp, Color.White)
                Spacer(Modifier.weight(1f))
                IconBtn("zap", { flash = !flash }, 22.dp, if (flash) Color(0xFFFFD60A) else Color.White, flash)
                Spacer(Modifier.weight(1f))
                IconBtn("gear", { Store.go("setgroup", "privacy") }, 22.dp, Color.White)
            }
            Column(Modifier.align(Alignment.CenterStart).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                listOf(Triple("textT", "إنشاء", { onTextStory() }), Triple("infinity", "Boomerang", { Store.toast("بومرانغ غير متوفر بعد") }), Triple("star", "التأثيرات", { Store.toast("اختر الفلاتر بعد التقاط الصورة") })).forEach { (ic, n, f) ->
                    Row(Modifier.pressScale(f, 0.94f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (ic == "textT") Box(Modifier.width(30.dp), contentAlignment = Alignment.Center) { T("Aa", 18.sp, 800, Color.White, lh = 1.1f) } else Ic(ic, 24.dp, Color.White)
                        T(n, 17.sp, 700, Color.White, lh = 1.2f)
                    }
                }
            }
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp).size(72.dp).clip(CircleShape).border(4.dp, Color.White, CircleShape).padding(6.dp).clip(CircleShape).background(if (shooting) Color(0xFFCCCCCC) else Color.White).pressScale({ shoot() }, 0.9f))
            Box(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 34.dp).size(44.dp).clip(RoundedCornerShape(10.dp)).border(2.dp, Color.White, RoundedCornerShape(12.dp)).pressScale(onGallery, 0.92f)) { Photo("s3", Modifier.fillMaxSize()) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp).navigationBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).pressScale({ front = !front }, 0.85f), contentAlignment = Alignment.Center) { Ic("flip", 24.dp, Color.White) }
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
    thumbs: List<String>, idx: Int, onIdx: (Int) -> Unit, onAdd: () -> Unit, onRemove: (Int) -> Unit, startText: Boolean, setMedia: (String) -> Unit,
    onClose: () -> Unit, onNext: () -> Unit,
) {
    var panel by remember { mutableStateOf(if (startText) "text" else "") }
    var tstyle by remember { mutableIntStateOf(0) }
    var typed by remember { mutableStateOf("") }
    var tcol by remember { mutableIntStateOf(0) }
    var bgIdx by remember { mutableIntStateOf(media.removePrefix("bg:").toIntOrNull() ?: 0) }
    val m = media
    val reel = mode == "reel"
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 4.dp).clip(RoundedCornerShape(26.dp)).background(Color(0xFF1C1C1F))) {
            StoryMedia(m, Modifier.fillMaxSize(), filter)
            Box(Modifier.fillMaxWidth().height(120.dp).background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent))))
            OvLayer(ovs, true) { ovs.remove(it); Store.toast("تم حذف العنصر") }
            Box(Modifier.align(Alignment.TopEnd).padding(10.dp).size(38.dp).clip(CircleShape).background(Color(0x66000000)).pressScale(onClose, 0.9f), contentAlignment = Alignment.Center) { Ic("x", 20.dp, Color.White) }
            if (music.isNotEmpty()) Row(Modifier.align(Alignment.TopStart).padding(12.dp).clip(CircleShape).background(Color(0x88000000)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Ic("music", 18.dp, Color.White); T(music.substringBefore(" —"), 14.sp, 700, Color.White, maxLines = 1, lh = 1.2f) }
            if (ovs.isNotEmpty()) T("اضغط مطولاً على عنصر لحذفه", 12.sp, 500, Color(0xCCFFFFFF), Modifier.align(Alignment.TopCenter).padding(top = 66.dp))
            // tools: vertical list like the Instagram story editor
            if (panel.isEmpty()) {
                var more by remember { mutableStateOf(false) }
                val main = listOf(
                    Triple("textT", "النص") { panel = "text"; typed = "" }, Triple("smile", "ملصقات") { panel = "stick" }, Triple("music", "الموسيقى") { panel = "music" },
                    Triple("star", "تأثيرات") { panel = "filt" }, Triple("at", "ذِكر") { panel = "text"; typed = "@" }, Triple("download", "حفظ") { saveToGallery(m) },
                )
                val extra = buildList<Triple<String, String, () -> Unit>> {
                    add(Triple("edit", "رسم") { Store.toast("الرسم قريباً") })
                    if (media.startsWith("bg:")) add(Triple("palette", "الخلفية") { bgIdx = (bgIdx + 1) % 12; setMedia("bg:$bgIdx") })
                    if (reel) { add(Triple("mic", "تعليق صوتي") { Store.toast("التسجيل الصوتي غير متوفر بعد") }); add(Triple("cc", if (cc) "الشروح ✓" else "شروح") { setCc(!cc) }) }
                }
                CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                    Column(Modifier.align(Alignment.CenterStart).padding(start = 10.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        (main + if (more) extra else emptyList()).forEach { t ->
                            Row(Modifier.pressScale(t.third, 0.93f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0x66000000)), contentAlignment = Alignment.Center) {
                                    if (t.first == "textT") T("Aa", 16.sp, 800, Color.White, lh = 1.1f) else Ic(t.first, 22.dp, Color.White) }
                                T(t.second, 14.sp, 700, Color.White, lh = 1.2f)
                            }
                        }
                        Row(Modifier.pressScale({ more = !more }, 0.93f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0x66000000)), contentAlignment = Alignment.Center) { Ic(if (more) "chevL" else "more", 22.dp, Color.White, modifier = Modifier.rotate(if (more) 90f else 0f)) }
                            T(if (more) "أقل" else "المزيد", 14.sp, 700, Color(0xCCFFFFFF), lh = 1.2f)
                        }
                    }
                }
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
                    Box(Modifier.pressScale({ if (typed.isNotBlank()) ovs.add(Ov("t$tstyle", typed.trim(), 0.5f, 0.45f, TCOL[tcol])); panel = "" }, 0.9f).padding(10.dp)) { T("تم", 18.sp, 800, Color(0xFF0095F6)) }
                }
                Box(Modifier.align(Alignment.Center).padding(24.dp)) {
                    if (typed.isEmpty()) T("اكتب شيئاً...", 28.sp, 700, Color(0x88FFFFFF), Modifier.align(Alignment.Center))
                    BasicTextField(typed, { typed = it }, Modifier.fillMaxWidth(), textStyle = TextStyle(fontFamily = Cairo, fontSize = 28.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, color = Color(TCOL[tcol]), textAlign = TextAlign.Center), cursorBrush = SolidColor(Color.White))
                }
                Column(Modifier.align(Alignment.BottomCenter).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("خلفية", "ظل", "أبيض", "توهج").forEachIndexed { i, n -> Box(Modifier.clip(CircleShape).background(if (tstyle == i) Color.White else Color(0x33FFFFFF)).pressScale({ tstyle = i }, 0.92f).padding(horizontal = 16.dp, vertical = 8.dp)) { T(n, 15.sp, 700, if (tstyle == i) Color.Black else Color.White, lh = 1.2f) } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    TCOL.forEachIndexed { i, c -> Box(Modifier.size(if (i == tcol) 38.dp else 30.dp).clip(CircleShape).background(Color(c)).border(2.dp, Color.White, CircleShape).pressScale({ tcol = i }, 0.85f)) }
                } }
            }
        }
        if (reel) LazyRow(Modifier.fillMaxWidth().padding(top = 8.dp), contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(thumbs.size) { i -> Box(Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)).border(if (i == idx) 2.5.dp else 0.dp, Color.White, RoundedCornerShape(10.dp)).pressScale({ onIdx(i) }, 0.92f)) {
                Photo(thumbs[i], Modifier.fillMaxSize())
                if (thumbs.size > 1 && i == idx) Box(Modifier.align(Alignment.TopEnd).size(20.dp).clip(CircleShape).background(Color(0xCC000000)).pressScale({ onRemove(i) }, 0.85f), contentAlignment = Alignment.Center) { Ic("x", 12.dp, Color.White, sw = 3f) } } }
            if (thumbs.size < 5) item { Box(Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF26262A)).pressScale(onAdd, 0.92f), contentAlignment = Alignment.Center) { Ic("plus2", 24.dp, Color.White) } }
        }
        if (reel) Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(CircleShape).background(Color(0xFF26262A)).pressScale({ panel = "filt" }, 0.95f).padding(horizontal = 20.dp, vertical = 11.dp)) { T("تعديل الفيديو", 14.sp, 800, Color.White, lh = 1.2f) }
            Spacer(Modifier.weight(1f))
            Row(Modifier.clip(CircleShape).background(Color(0xFF4F5BFF)).pressScale(onNext, 0.95f).padding(horizontal = 22.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                T("التالي", 15.sp, 800, Color.White, lh = 1.2f); Spacer(Modifier.width(8.dp)); Ic("arrowL", 17.dp, Color.White) }
        } else Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.weight(1f).height(46.dp).clip(CircleShape).background(Color(0xFF26262A)).pressScale(onNext, 0.95f).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Avatar(Store.m().avatar, 30.dp); T("قصتك", 15.sp, 800, Color.White, lh = 1.2f, maxLines = 1) }
            Row(Modifier.weight(1.5f).height(46.dp).clip(CircleShape).background(Color(0xFF26262A)).pressScale({ Store.toast("الأصدقاء المقربون قريباً") }, 0.95f).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFF22C55E)), contentAlignment = Alignment.Center) { Ic("star", 16.dp, Color.White, filled = true) }
                T("الأصدقاء المقربون", 14.sp, 800, Color.White, lh = 1.2f, maxLines = 1) }
            Box(Modifier.size(46.dp).clip(CircleShape).background(Color(0xFF4F5BFF)).pressScale(onNext, 0.92f), contentAlignment = Alignment.Center) { Ic("chevL", 22.dp, Color.White) }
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
private fun FinalStage(medias: List<String>, filter: Int, cap: String, setCap: (String) -> Unit, music: String, opts: PubOpts, onShare: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn("chevR", onBack, 28.dp)
            T("ريلز جديد", 21.sp, 800, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box { StoryMedia(medias.first(), Modifier.width(100.dp).height(160.dp).clip(RoundedCornerShape(14.dp)), filter)
                    if (medias.size > 1) T("${medias.size}", 12.sp, 800, Color.White, Modifier.align(Alignment.TopEnd).padding(6.dp).clip(CircleShape).background(Color(0x99000000)).padding(horizontal = 7.dp, vertical = 2.dp), lh = 1.2f) }
                Box(Modifier.weight(1f)) { CaptionBox(cap, setCap, "اكتب وصفاً لريلز... استخدم # للهاشتاغات", 150.dp) }
            }
            Divider()
            if (music.isNotEmpty()) Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Ic("music", 22.dp); T(music, 15.sp, 600) }
            OptionsSection(opts, "الريلز")
            Spacer(Modifier.height(16.dp))
        }
        Btn("مشاركة", onShare, Modifier.fillMaxWidth().padding(16.dp), "b")
    }
}
