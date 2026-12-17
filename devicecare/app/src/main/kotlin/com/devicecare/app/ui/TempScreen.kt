package com.devicecare.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.devicecare.app.core.Perm
import com.devicecare.app.engine.Fmt
import com.devicecare.app.engine.JunkType

private val TEMP_TYPES = listOf(JunkType.TRASH, JunkType.TEMP, JunkType.PARTIAL, JunkType.THUMBS, JunkType.LOG)

/** Section 4: temporary files and files that were "deleted" but still sit in trash folders. */
@Composable
fun TempScreen(perms: PermState, onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as android.app.Application
    val vm: JunkViewModel = viewModel(key = "temp", factory = JunkViewModel.Factory(app, TEMP_TYPES, false))
    Page("الملفات المؤقتة والمحذوفة", onBack) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { NeedPerms(perms, listOf(Perm.ALL_FILES)) }
                item { StorageCard(vm) }
                item {
                    Card {
                        H("شنو يدوّر عليه؟")
                        Dim("• سلة المحذوفات: صور وفيديوات «انحذفت» بس باقية بمجلدات .trash و .trashed و LOST.DIR\n• ملفات مؤقتة (tmp, bak, old) وتنزيلات ناقصة\n• ذاكرة الصور المصغرة\n• ملفات السجل (log)\nكلها تظهر لك أول، وانت تحدد وتأكد قبل أي حذف.")
                        Gap(8.dp)
                        Primary(
                            when (vm.phase) { Phase.SCANNING -> "جاري الفحص… ${vm.seen} ملف"; Phase.READY, Phase.DONE -> "إعادة الفحص"; else -> "ابدأ الفحص" },
                            Modifier.fillMaxWidth(),
                            enabled = vm.phase != Phase.SCANNING && vm.phase != Phase.DELETING && perms.granted(Perm.ALL_FILES),
                        ) { vm.scan() }
                    }
                }
                item {
                    Card {
                        H("كاش تطبيق حارس الجهاز")
                        Labeled("الحجم", Fmt.bytes(vm.ownCache))
                        vm.ownCacheFreed?.let { Labeled("تم تحرير", Fmt.bytes(it), C.ok) }
                        Gap(6.dp)
                        Ghost("امسح الكاش", color = C.accent) { vm.clearOwnCache() }
                        Gap(4.dp)
                        Dim("كاش التطبيقات الثانية يحميه أندرويد: افتح «أكثر التطبيقات كاش» من التنظيف الشامل وامسحه من شاشة التخزين الرسمية.")
                    }
                }
                item { ResultCard(vm) }
                if (vm.phase == Phase.READY || vm.phase == Phase.DONE) {
                    if (vm.items.isEmpty()) item { Dim("ما لقيت ملفات مؤقتة أو محذوفة. جهازك نظيف.", Modifier.padding(8.dp)) }
                    junkItems(vm)
                }
                item { Spacer(Modifier.padding(bottom = 90.dp)) }
            }
            DeleteBar(vm, Modifier.align(Alignment.BottomCenter))
        }
    }
}
