package com.jusoor.app

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import java.io.File

fun mediaList(s: String) = s.split("|").filter { it.isNotEmpty() }

private fun bitmapOf(key: String): Bitmap? = try {
    if (key.startsWith("f:")) BitmapFactory.decodeFile(key.removePrefix("f:"))
    else Imgs.ids[key]?.let { BitmapFactory.decodeResource(Store.ctx.resources, it) }
} catch (_: Throwable) { null }

fun saveToGallery(key: String) {
    val ctx = Store.ctx
    try {
        val video = key.startsWith("v:")
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "jusoor_${System.currentTimeMillis()}" + if (video) ".mp4" else ".jpg")
            put(MediaStore.MediaColumns.MIME_TYPE, if (video) "video/mp4" else "image/jpeg")
            if (android.os.Build.VERSION.SDK_INT >= 29) put(MediaStore.MediaColumns.RELATIVE_PATH, (if (video) "Movies" else "Pictures") + "/Jusoor")
        }
        val uri = ctx.contentResolver.insert(if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri == null) { Store.toast("تعذر الحفظ"); return }
        ctx.contentResolver.openOutputStream(uri)?.use { o ->
            if (video) File(key.removePrefix("v:")).inputStream().use { it.copyTo(o) }
            else bitmapOf(key)?.compress(Bitmap.CompressFormat.JPEG, 95, o)
        }
        Store.toast("تم الحفظ في المعرض")
    } catch (_: Throwable) { Store.toast("تعذر الحفظ، تحقق من الصلاحيات") }
}

fun shareExternal(key: String, text: String = "") {
    val ctx = Store.ctx
    try {
        val video = key.startsWith("v:")
        val file = if (key.startsWith("f:") || video) File(key.substring(2)) else File(ctx.cacheDir, "share_${key}.jpg").also { f -> bitmapOf(key)?.compress(Bitmap.CompressFormat.JPEG, 95, f.outputStream()) }
        val uri = FileProvider.getUriForFile(ctx, "com.jusoor.app.files", file)
        val i = Intent(Intent.ACTION_SEND).apply { type = if (video) "video/mp4" else "image/jpeg"; putExtra(Intent.EXTRA_STREAM, uri); if (text.isNotEmpty()) putExtra(Intent.EXTRA_TEXT, text); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        ctx.startActivity(Intent.createChooser(i, "مشاركة").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Throwable) { Store.toast("تعذرت المشاركة") }
}

@Composable
fun ViewerScreen(media: String, start: Int, caption: String = "") {
    val list = remember(media) { mediaList(media) }
    val pager = rememberPagerState(start.coerceIn(0, (list.size - 1).coerceAtLeast(0))) { list.size }
    var ui by remember { mutableStateOf(true) }
    var share by remember { mutableStateOf(false) }
    val cur = list.getOrElse(pager.currentPage) { "none" }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pager, Modifier.fillMaxSize(), key = { it }) { i ->
            val k = list[i]
            if (k.startsWith("v:")) {
                AndroidView({ c -> VideoView(c).apply { setVideoPath(k.removePrefix("v:")); val mc = MediaController(c); mc.setAnchorView(this); setMediaController(mc); setOnPreparedListener { it.isLooping = false; start() } } }, Modifier.fillMaxSize().padding(vertical = 80.dp))
            } else {
                var sc by remember { mutableFloatStateOf(1f) }; var ox by remember { mutableFloatStateOf(0f) }; var oy by remember { mutableFloatStateOf(0f) }
                Box(Modifier.fillMaxSize().pointerInput(Unit) {
                    detectTapGestures(onTap = { ui = !ui }, onDoubleTap = { if (sc > 1f) { sc = 1f; ox = 0f; oy = 0f } else sc = 2.5f })
                }.pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ -> sc = (sc * zoom).coerceIn(1f, 5f); if (sc > 1f) { ox += pan.x; oy += pan.y } else { ox = 0f; oy = 0f } }
                }) { Photo(k, Modifier.fillMaxSize().graphicsLayer { scaleX = sc; scaleY = sc; translationX = ox; translationY = oy }, ContentScale.Fit) }
            }
        }
        if (ui) {
            Row(Modifier.fillMaxWidth().background(Color(0x88000000)).statusBarsPadding().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn("x", { Store.back() }, 24.dp, Color.White)
                T(if (list.size > 1) "${pager.currentPage + 1} / ${list.size}" else "", 15.sp, 700, Color.White, Modifier.weight(1f))
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0x99000000)).navigationBarsPadding().padding(12.dp)) {
                if (caption.isNotEmpty()) T(caption, 14.sp, 400, Color.White, Modifier.padding(bottom = 10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ViewerAct("download", "حفظ") { saveToGallery(cur) }
                    ViewerAct("send", "إرسال بالمحادثات") { share = true }
                    ViewerAct("fwd", "مشاركة خارجية") { shareExternal(cur, caption) }
                }
            }
        }
        Sheet(share, { share = false }) {
            T("إرسال إلى", 18.sp, 800, modifier = Modifier.padding(14.dp))
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
                PEOPLE.filter { Store.m().blocked[it.id] != true }.forEach { pr -> var sent by remember { mutableStateOf(false) }
                    PersonRow(pr, onClick = {}, right = { Btn(if (sent) "تم" else "إرسال", { if (!sent) { sent = true; Store.send(pr.id, caption, img = cur) } }, style = if (sent) "s" else "p", small = true) }) }
            }
        }
    }
}

@Composable
fun ViewerAct(icon: String, label: String, onClick: () -> Unit) {
    Column(Modifier.pressScale(onClick, 0.9f).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) { Ic(icon, 26.dp, Color.White); T(label, 12.sp, 500, Color.White) }
}
