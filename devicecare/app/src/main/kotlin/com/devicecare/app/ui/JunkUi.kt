package com.devicecare.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color


import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devicecare.app.engine.Fmt
import com.devicecare.app.engine.JunkType
import com.devicecare.app.storage.FoundFile

private const val ROW_LIMIT = 200

fun JunkType.color(): Color = when (this) {
    JunkType.RISKY -> C.danger
    JunkType.APK -> C.warn
    JunkType.DUPLICATE -> Color(0xFF5B8CFF)
    JunkType.LARGE -> Color(0xFF9B6BFF)
    JunkType.EMPTY_DIR -> C.dim
    JunkType.TRASH -> Color(0xFF5B8CFF)
    JunkType.TEMP -> C.accent
    JunkType.PARTIAL -> C.cyan
    JunkType.THUMBS -> C.gold
    JunkType.LOG -> C.dim
}

/** Adds one header + the file rows for every junk type that has results. */
fun LazyListScope.junkItems(vm: JunkViewModel) {
    for (type in vm.want) {
        val list = vm.items.filter { it.type == type }
        if (list.isEmpty()) continue
        item(key = "h_$type") {
            val all = list.all { it.path in vm.selected }
            Card(color = C.card2, border = type.color().copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(type.color()))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        H(type.title)
                        Dim("${list.size} عنصر • ${Fmt.bytes(list.sumOf { it.size })}")
                    }
                    Ghost(if (all) "إلغاء الكل" else "تحديد الكل", color = C.accent) { vm.toggleType(type, !all) }
                }
            }
        }
        items(list.take(ROW_LIMIT), key = { it.path }) { f -> FileRow(f, f.path in vm.selected) { vm.toggle(f.path) } }
        if (list.size > ROW_LIMIT) item(key = "m_$type") { Dim("… و ${list.size - ROW_LIMIT} عنصر ثاني (يندخلون بـ«تحديد الكل»)", Modifier.padding(8.dp)) }
    }
}

@Composable
private fun FileRow(f: FoundFile, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked, { onToggle() })
        val ctx = androidx.compose.ui.platform.LocalContext.current
        Column(Modifier.weight(1f).then(if (f.isDir) Modifier else Modifier.clickable { openFile(ctx, f.path) })) {
            Text(f.name, color = C.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(f.rel, color = C.dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!f.isDir && f.modified > 0) Text("آخر تعديل ${fmtDate(f.modified)}", color = C.dim, fontSize = 11.sp)
            if (f.note != null) Text(f.note, color = if (f.type == JunkType.RISKY) C.danger else C.gold, fontSize = 11.sp)
        }
        Spacer(Modifier.width(6.dp))
        Text(Fmt.bytes(f.size), color = C.dim, fontSize = 12.sp)
    }
}

/** Bottom bar + confirmation dialog + result for deleting the selected files. */
@Composable
fun DeleteBar(vm: JunkViewModel, modifier: Modifier = Modifier) {
    var confirm by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val sel = vm.selectedItems()
    Column(
        modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, C.bg0.copy(alpha = 0.96f)))).padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 14.dp),
    ) {
        if (vm.phase == Phase.DELETING) {
            Card { Text("جاري الحذف…", color = C.text); Gap(6.dp); Bar(vm.deleteProgress, C.danger) }
        } else if (sel.isNotEmpty()) {
            Primary("حذف المحدد (${sel.size} • ${Fmt.bytes(sel.sumOf { it.size })})", Modifier.fillMaxWidth(), color = C.danger) { confirm = true }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("تأكيد الحذف النهائي") },
            text = {
                Column {
                    Text("راح تنحذف ${sel.size} عنصر (${Fmt.bytes(sel.sumOf { it.size })}) نهائياً. ما تكدر ترجّعها.")
                    Gap(8.dp)
                    sel.groupBy { it.type }.forEach { (t, l) -> Text("• ${t.title}: ${l.size}", fontSize = 13.sp) }
                    Gap(10.dp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(vm.secure, { vm.changeSecure(it) })
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("حذف آمن", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("يمسح محتوى الملف بأصفار قبل حذفه (الملفات لحد 64MB). ذاكرة الفلاش ممكن تحتفظ بنسخ قديمة رغم هذا.", fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { confirm = false; vm.deleteSelected() }) { Text("احذف نهائياً", color = C.danger) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("إلغاء") } },
        )
    }
}

@Composable
fun ResultCard(vm: JunkViewModel) {
    val r = vm.result ?: return
    Card(color = C.card2, border = C.ok.copy(alpha = 0.4f)) {
        H("تم الحذف")
        Gap(4.dp)
        Labeled("ملفات محذوفة", "${r.deleted}", C.ok)
        Labeled("مساحة محررة", Fmt.bytes(r.freed), C.ok)
        if (r.failed.isNotEmpty()) Labeled("ما انحذفت (محمية أو مستخدمة)", "${r.failed.size}", C.warn)
    }
}

@Composable
fun StorageCard(vm: JunkViewModel) {
    val used = vm.storageTotal - vm.storageFree
    val low = vm.storageFree * 10 < vm.storageTotal
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Gauge(Fmt.percent(used, vm.storageTotal) / 100f, "${Fmt.percent(used, vm.storageTotal)}%", "مستخدم", if (low) C.danger else C.cyan, 84.dp)
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                H("التخزين")
                Gap(4.dp)
                Labeled("المستخدم", Fmt.bytes(used))
                Labeled("الفاضي", Fmt.bytes(vm.storageFree), if (low) C.danger else C.ok)
                Labeled("الإجمالي", Fmt.bytes(vm.storageTotal))
            }
        }
    }
}
