package com.apkanalyzer.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apkanalyzer.app.core.FileKind
import com.apkanalyzer.app.core.kindOf
import com.apkanalyzer.app.engine.Fmt

private const val ROW_LIMIT = 500

@Composable
fun FileTreeScreen(vm: AppModel, onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val list = remember(vm.entries, query) {
        vm.entries.filter { query.isBlank() || it.relPath.contains(query, ignoreCase = true) }
    }
    Column(Modifier.fillMaxSize().background(C.bg).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("←", color = C.text, fontSize = 20.sp, modifier = Modifier.clickable(onClick = onBack).padding(8.dp))
            Spacer(Modifier.width(8.dp))
            Text(t("كل الملفات (${vm.entries.size})", "All files (${vm.entries.size})"), color = C.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(query, { query = it }, singleLine = true, placeholder = { Text(t("ابحث باسم الملف", "Search by file name")) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(list.take(ROW_LIMIT), key = { it.relPath }) { f ->
                val kind = kindOf(f.relPath)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(C.card2)
                        .clickable { vm.openFile(f.relPath) }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(kindBadge(kind), color = kindColor(kind), fontSize = 10.sp, modifier = Modifier.width(46.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.relPath, color = C.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(Fmt.bytes(f.sizeBytes), color = C.dim, fontSize = 11.sp)
                }
            }
            if (list.size > ROW_LIMIT) item { Dim(t("… و ${list.size - ROW_LIMIT} ملف إضافي. ضيّق البحث.", "… and ${list.size - ROW_LIMIT} more files. Narrow your search.")) }
        }
    }
}

private fun kindBadge(k: FileKind) = when (k) {
    FileKind.SMALI -> "smali"
    FileKind.TEXT -> "text"
    FileKind.IMAGE -> "img"
    FileKind.BINARY_XML -> "xml*"
    FileKind.BINARY -> "bin"
}

@Composable
private fun kindColor(k: FileKind) = when (k) {
    FileKind.SMALI -> C.red
    FileKind.TEXT -> C.green
    FileKind.IMAGE -> C.amber
    else -> C.dim
}
