package com.devicecare.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.unit.dp
import com.devicecare.app.core.Perm
import com.devicecare.app.engine.Fmt
import com.devicecare.app.engine.JunkType

private val TEMP_TYPES = listOf(JunkType.TRASH, JunkType.TEMP, JunkType.PARTIAL, JunkType.THUMBS, JunkType.LOG)

/** Section 4: temporary files and files that were "deleted" but still sit in trash folders. */
@Composable
fun TempScreen(perms: PermState, onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as android.app.Application
    val vm: JunkViewModel = viewModel(key = "temp", factory = JunkViewModel.Factory(app, TEMP_TYPES, false))
    Page(Sec.TEMP.title, onBack, glow = Sec.TEMP.a) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    SectionHero(
                        Sec.TEMP,
                        "• سلة المحذوفات: صور وفيديوات «انحذفت» بس باقية بمجلدات .trash و .trashed و LOST.DIR\n• ملفات مؤقتة (tmp, bak, old) وتنزيلات ناقصة\n• ذاكرة الصور المصغّرة وملفات السجل\nتظهر لك أول، وانت تحدد وتأكد قبل أي حذف.",
                    ) {
                        Gap(14.dp)
                        HeroButton(
                            when (vm.phase) { Phase.SCANNING -> "جاري الفحص… ${vm.seen} ملف"; Phase.READY, Phase.DONE -> "إعادة الفحص"; else -> "ابدأ الفحص" },
                            Sec.TEMP.deepA, Modifier.fillMaxWidth(),
                            enabled = vm.phase != Phase.SCANNING && vm.phase != Phase.DELETING && perms.granted(Perm.ALL_FILES),
                        ) { vm.scan() }
                    }
                }
                item { NeedPerms(perms, listOf(Perm.ALL_FILES)) }
                item { StorageCard(vm) }
                item {
                    Card {
                        H("كاش تطبيق حارس الجهاز")
                        Gap(4.dp)
                        Labeled("الحجم", Fmt.bytes(vm.ownCache))
                        vm.ownCacheFreed?.let { Labeled("تم تحرير", Fmt.bytes(it), C.ok) }
                        Gap(8.dp)
                        Ghost("امسح الكاش", color = C.accent) { vm.clearOwnCache() }
                        Gap(8.dp)
                        Dim("كاش التطبيقات الثانية يحميه أندرويد: افتح «أكثر التطبيقات كاش» من التنظيف الشامل وامسحه من شاشة التخزين الرسمية.")
                    }
                }
                item { ResultCard(vm) }
                if (vm.phase == Phase.READY || vm.phase == Phase.DONE) {
                    if (vm.items.isEmpty()) item { Dim("ما لقيت ملفات مؤقتة أو محذوفة. جهازك نظيف.", Modifier.padding(8.dp)) }
                    junkItems(vm)
                }
                item { Spacer(Modifier.padding(bottom = 100.dp)) }
            }
            DeleteBar(vm, Modifier.align(Alignment.BottomCenter))
        }
    }
}
