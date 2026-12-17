package com.devicecare.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devicecare.app.core.Perm

/** Small warning card shown inside a feature when it lacks permissions. */
@Composable
fun NeedPerms(state: PermState, perms: List<Perm>) {
    val miss = state.missing(perms)
    if (miss.isEmpty()) return
    Card(color = C.card2, border = C.gold.copy(alpha = 0.35f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Glyph(Ic.LOCK, C.gold, 20.dp)
            Spacer(Modifier.width(8.dp))
            Text("صلاحيات ناقصة لهذه الميزة", color = C.gold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        }
        Gap(6.dp)
        miss.forEach { p ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(p.title, color = C.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Dim(p.why)
                }
                Spacer(Modifier.width(8.dp))
                Ghost("منح", color = C.accent) { state.request(p) }
            }
        }
    }
}

@Composable
fun PermissionsScreen(state: PermState, onBack: () -> Unit) {
    Page("الصلاحيات", onBack) {
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                val ok = Perm.entries.count { state.granted(it) }
                val total = Perm.entries.size
                Card(border = (if (ok == total) C.ok else C.gold).copy(alpha = 0.35f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ScoreRing(ok * 100 / total, if (ok == total) C.ok else C.gold, 88.dp)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            H("$ok من $total ممنوحة")
                            Gap(4.dp)
                            Dim("كل صلاحية تنفتح لها شاشة النظام الرسمية، وانت اللي توافق. ما في تطبيق يكدر يمنح نفسه صلاحيات خاصة.")
                        }
                    }
                }
            }
            items(Perm.entries.toList()) { p ->
                val g = state.granted(p)
                Card(border = if (g) C.ok.copy(alpha = 0.25f) else C.line) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.title, color = C.text, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            Gap(2.dp)
                            Dim(p.why)
                        }
                        Spacer(Modifier.width(8.dp))
                        if (g) Chip("ممنوحة", C.ok) else Ghost("منح", color = C.accent) { state.request(p) }
                    }
                }
            }
            item { Spacer(Modifier.padding(bottom = 24.dp)) }
        }
    }
}
