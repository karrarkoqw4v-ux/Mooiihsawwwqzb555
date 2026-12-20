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
