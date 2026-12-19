package com.devicecare.app.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.webkit.MimeTypeMap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.devicecare.app.core.Perm
import com.devicecare.app.engine.Fmt
import com.devicecare.app.engine.JunkClassifier
import com.devicecare.app.engine.JunkType
import com.devicecare.app.storage.Cleaner
import com.devicecare.app.storage.FileScanner
import com.devicecare.app.storage.FoundFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class FCat(val title: String, val exts: Set<String>, val color: androidx.compose.ui.graphics.Color) {
    IMAGES("صور", setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "dng"), androidx.compose.ui.graphics.Color(0xFF34C8FF)),
    VIDEO("فيديو", setOf("mp4", "mkv", "avi", "mov", "3gp", "webm", "flv", "ts"), androidx.compose.ui.graphics.Color(0xFFFF5C9A)),
    AUDIO("صوت", setOf("mp3", "m4a", "aac", "wav", "flac", "ogg", "opus", "amr"), androidx.compose.ui.graphics.Color(0xFF9B6BFF)),
    DOCS("مستندات", setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "epub", "zip", "rar", "7z"), androidx.compose.ui.graphics.Color(0xFFFFC23D)),
    APK("APK", setOf("apk", "xapk", "apks"), androidx.compose.ui.graphics.Color(0xFF2DD4A7)),
    ALL("الكل", emptySet(), androidx.compose.ui.graphics.Color(0xFF8E9AAF)),
}

enum class FSort(val title: String) { DATE("الأحدث"), SIZE("الأكبر"), NAME("الاسم") }

class FilesViewModel(app: Application) : AndroidViewModel(app) {
    var all by mutableStateOf<List<FoundFile>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var cat by mutableStateOf(FCat.IMAGES)
    var sort by mutableStateOf(FSort.DATE)
    var query by mutableStateOf("")
    var selected by mutableStateOf<Set<String>>(emptySet()); private set
    var message by mutableStateOf<String?>(null)
    var deleting by mutableStateOf(false); private set

    fun load() {
        if (loading) return
        loading = true
        viewModelScope.launch {
            all = withContext(Dispatchers.IO) { walk() }
            loading = false
        }
    }

    private fun walk(): List<FoundFile> {
        val root = FileScanner.root()
        val out = ArrayList<FoundFile>()
        val stack = ArrayDeque<File>()
        stack.add(root)
        val base = root.path
        while (stack.isNotEmpty() && out.size < 300_000) {
            val d = stack.removeLast()
            val kids = d.listFiles() ?: continue
            for (k in kids) {
                val rel = k.path.removePrefix(base).trim('/')
                if (JunkClassifier.isProtected(rel)) continue
                if (k.isDirectory) stack.add(k)
                else out.add(FoundFile(k.path, rel, k.length(), JunkType.LARGE, null, false, k.lastModified()))
            }
        }
        return out
    }

    fun category(f: FoundFile): FCat {
        val e = f.name.substringAfterLast('.', "").lowercase()
        return FCat.entries.firstOrNull { it != FCat.ALL && e in it.exts } ?: FCat.ALL
    }

    fun visible(): List<FoundFile> {
        val q = query.trim().lowercase()
        val l = all.filter { (cat == FCat.ALL || category(it) == cat) && (q.isEmpty() || it.name.lowercase().contains(q)) }
        return when (sort) {
            FSort.DATE -> l.sortedByDescending { it.modified }
            FSort.SIZE -> l.sortedByDescending { it.size }
            FSort.NAME -> l.sortedBy { it.name.lowercase() }
        }
    }

    fun count(c: FCat) = if (c == FCat.ALL) all.size else all.count { category(it) == c }

    fun toggle(p: String) { selected = if (p in selected) selected - p else selected + p }
    fun clearSel() { selected = emptySet() }

    fun deleteSelected(secure: Boolean) {
        val items = all.filter { it.path in selected }
        if (items.isEmpty() || deleting) return
        deleting = true
        viewModelScope.launch {
            val r = Cleaner.delete(getApplication(), items, secure)
            val gone = items.map { it.path }.toSet() - r.failed.toSet()
            all = all.filter { it.path !in gone }
            selected = emptySet()
            deleting = false
            message = "انحذف ${r.deleted} ملف • تحرّر ${Fmt.bytes(r.freed)}" + if (r.failed.isNotEmpty()) " • تعذّر ${r.failed.size}" else ""
        }
    }
}

private val dateFmt = SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale.ENGLISH)
fun fmtDate(ms: Long): String = if (ms <= 0) "—" else dateFmt.format(Date(ms))

/** Opens any file with the app the user's phone chooses for that format. */
fun openFile(ctx: android.content.Context, path: String): Boolean {
    return try {
        val f = File(path)
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        val ext = f.extension.lowercase()
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
        val i = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        true
    } catch (e: Exception) {
        false
    }
}

@Composable
private fun Thumb(path: String, cat: FCat) {
    val bmp by produceState<Bitmap?>(null, path) {
        value = if (cat != FCat.IMAGES) null else withContext(Dispatchers.IO) {
            try {
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, o)
                var s = 1
                while (o.outWidth / (s * 2) >= 160 && o.outHeight / (s * 2) >= 160) s *= 2
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = s })
            } catch (e: Throwable) { null }
        }
    }
    val shape = RoundedCornerShape(12.dp)
    Box(Modifier.size(52.dp).clip(shape).background(cat.color.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
        val b = bmp
        if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(cat.title.take(1), color = cat.color, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
    }
}

@Composable
fun FilesScreen(perms: PermState, onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as Application
    val ctx = LocalContext.current
    val vm: FilesViewModel = viewModel()
    val ok = perms.granted(Perm.ALL_FILES)
    LaunchedEffect(ok) { if (ok && vm.all.isEmpty()) vm.load() }
    var confirm by remember { mutableStateOf(false) }
    var secure by remember { mutableStateOf(false) }
    Page(Sec.FILES.title, onBack, glow = Sec.FILES.a) {
        Box(Modifier.fillMaxSize()) {
            val list = vm.visible()
            LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 110.dp)) {
                item {
                    SectionHero(Sec.FILES, "اضغط على أي ملف ينفتح (أي صيغة)، وكل ملف يبين تاريخه وحجمه. الحذف فقط بعد ما تحدد وتأكد. مجلد Android محمي ولا يظهر.") {
                        Gap(12.dp)
                        HeroButton(if (vm.loading) "جاري القراءة… ${vm.all.size}" else "حدّث القائمة", Sec.FILES.deepA, Modifier.fillMaxWidth(), enabled = ok && !vm.loading) { vm.load() }
                    }
                }
                item { NeedPerms(perms, listOf(Perm.ALL_FILES)) }
                item {
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(FCat.entries.toList()) { c ->
                            val on = vm.cat == c
                            Text(
                                "${c.title} ${vm.count(c)}",
                                color = if (on) androidx.compose.ui.graphics.Color.White else C.dim,
                                fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) c.color else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.07f))
                                    .clickable { vm.cat = c }.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FSort.entries.forEach { s ->
                            Text(
                                s.title, color = if (vm.sort == s) C.accent else C.dim, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(RoundedCornerShape(50)).clickable { vm.sort = s }.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                item {
                    androidx.compose.material3.OutlinedTextField(
                        value = vm.query, onValueChange = { vm.query = it }, singleLine = true,
                        placeholder = { Text("ابحث باسم الملف") }, modifier = Modifier.fillMaxWidth(),
                    )
                }
                vm.message?.let { m -> item { Card(color = C.card2, border = C.ok.copy(alpha = 0.4f)) { Text(m, color = C.ok, fontSize = 13.sp) } } }
                if (ok && !vm.loading && list.isEmpty()) item { Dim("ما في ملفات بهذا القسم.", Modifier.padding(8.dp)) }
                items(list.take(400), key = { it.path }) { f ->
                    val c = vm.category(f)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.05f))
                            .clickable { if (!openFile(ctx, f.path)) vm.message = "ما لقيت تطبيق يفتح هذا النوع من الملفات" }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Thumb(f.path, c)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(f.name, color = C.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${fmtDate(f.modified)}  •  ${Fmt.bytes(f.size)}", color = C.dim, fontSize = 11.sp)
                            Text(f.rel.substringBeforeLast('/', ""), color = C.dim, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Checkbox(f.path in vm.selected, { vm.toggle(f.path) })
                    }
                }
                if (list.size > 400) item { Dim("يظهر أول 400 ملف. استخدم البحث للتضييق.", Modifier.padding(8.dp)) }
            }
            if (vm.selected.isNotEmpty() || vm.deleting) {
                val sel = vm.all.filter { it.path in vm.selected }
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp)) {
                    if (vm.deleting) Card { Text("جاري الحذف…", color = C.text) }
                    else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Primary("حذف (${sel.size} • ${Fmt.bytes(sel.sumOf { it.size })})", Modifier.weight(1f), color = C.danger) { confirm = true }
                        Ghost("إلغاء التحديد") { vm.clearSel() }
                    }
                }
            }
        }
    }
    if (confirm) {
        val sel = vm.all.filter { it.path in vm.selected }
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("تأكيد الحذف النهائي") },
            text = {
                Column {
                    Text("راح تنحذف ${sel.size} ملف (${Fmt.bytes(sel.sumOf { it.size })}) نهائياً ولا تنرجع.")
                    Gap(6.dp)
                    sel.take(5).forEach { Text("• ${it.name}  (${fmtDate(it.modified)})", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    if (sel.size > 5) Text("… و ${sel.size - 5} ثانيين", fontSize = 12.sp)
                    Gap(8.dp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Switch(secure, { secure = it })
                        Spacer(Modifier.width(8.dp))
                        Text("حذف آمن (يمسح المحتوى بأصفار لحد 64MB)", fontSize = 12.sp)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { confirm = false; vm.deleteSelected(secure) }) { Text("احذف نهائياً", color = C.danger) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("إلغاء") } },
        )
    }
}
