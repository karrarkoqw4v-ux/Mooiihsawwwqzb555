package com.devicecare.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.devicecare.app.core.Perm
import com.devicecare.app.core.Perms
import com.devicecare.app.engine.Fmt
import com.devicecare.app.engine.JunkType
import com.devicecare.app.storage.AppSize

private val CLEAN_TYPES = listOf(JunkType.RISKY, JunkType.APK, JunkType.DUPLICATE, JunkType.LARGE, JunkType.EMPTY_DIR)

/** Section 2: full clean-up and speed-up. Nothing is deleted until the user ticks files and confirms. */
@Composable
fun CleanScreen(perms: PermState, onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as android.app.Application
    val vm: JunkViewModel = viewModel(key = "clean", factory = JunkViewModel.Factory(app, CLEAN_TYPES, true))
    Page("تنظيف وتسريع شامل", onBack) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { NeedPerms(perms, listOf(Perm.ALL_FILES, Perm.USAGE)) }
                item { StorageCard(vm) }
                item {
                    Card {
                        H("تسريع الذاكرة")
                        Dim("يوقف عمليات الخلفية لتطبيقاتك (مو القفل ولا الكيبورد ولا المكالمات). التطبيقات ترجع تشتغل طبيعي لما تحتاج.")
                        Gap(8.dp)
                        Primary(if (vm.boosting) "جاري التسريع…" else "سرّع الآن", Modifier.fillMaxWidth(), enabled = !vm.boosting) { vm.boost() }
                        vm.boostResult?.let {
                            Gap(8.dp)
                            Labeled("تطبيقات تم إيقاف خلفيتها", "${it.signalled}")
                            Labeled("الرام الفاضية", "${Fmt.bytes(it.before.avail)} ← ${Fmt.bytes(it.after.avail)}")
                            Labeled("المتحرر فعلياً", Fmt.bytes(it.freed), C.ok)
                        }
                    }
                }
                item {
                    Card {
                        H("فحص الملفات")
                        Dim("يدوّر على: ملفات مشبوهة (امتداد مزدوج، تنفيذية)، APK متروكة، ملفات مكررة، ملفات كبيرة فوق 100MB، ومجلدات فارغة. تظهر لك كلها وانت تحدد.")
                        Gap(8.dp)
                        Primary(
                            when (vm.phase) { Phase.SCANNING -> "جاري الفحص… ${vm.seen} ملف"; Phase.READY, Phase.DONE -> "إعادة الفحص"; else -> "ابدأ الفحص" },
                            Modifier.fillMaxWidth(),
                            enabled = vm.phase != Phase.SCANNING && vm.phase != Phase.DELETING && perms.granted(Perm.ALL_FILES),
                        ) { vm.scan() }
                    }
                }
                item { ResultCard(vm) }
                if (vm.phase == Phase.READY || vm.phase == Phase.DONE) {
                    if (vm.items.isEmpty()) item { Dim("ما لقيت شي يستاهل التنظيف.", Modifier.padding(8.dp)) }
                    junkItems(vm)
                    if (vm.caches.isNotEmpty()) {
                        item { H("أكثر التطبيقات كاش", Modifier.padding(top = 8.dp)) }
                        items(vm.caches, key = { "c_" + it.pkg }) { CacheRow(it) }
                    }
                }
                item { Spacer(Modifier.padding(bottom = 90.dp)) }
            }
            DeleteBar(vm, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun CacheRow(a: AppSize) {
    val ctx = LocalContext.current
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(a.pkg, 38.dp)
            Spacer(Modifier.width(10.dp))
            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                Text(a.label, color = C.text, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                Dim("كاش ${Fmt.bytes(a.cache)} • بيانات ${Fmt.bytes(a.data)}")
            }
            Ghost("تخزين التطبيق", color = C.accent) { ctx.startActivity(Perms.appDetailsIntent(a.pkg)) }
        }
    }
}
