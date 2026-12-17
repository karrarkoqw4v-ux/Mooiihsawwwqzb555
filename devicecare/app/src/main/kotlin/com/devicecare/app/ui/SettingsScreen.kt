package com.devicecare.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.devicecare.app.game.FocusKeys

/** App-wide settings (separate from the per-game focus-mode settings). */
@Composable
fun SettingsScreen(onBack: () -> Unit, onFocus: () -> Unit) {
    val vm: FocusViewModel = viewModel()
    val c = vm.cfg
    Page("الإعدادات", onBack, glow = C.cyan) {
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Group("الإشعار الحي", Ic.BELL, C.gold) {
                    Label("تحديث الحرارة والهيرتز كل")
                    Seg(listOf("1 ث" to 1, "2 ث" to 2, "5 ث" to 5), c.liveSec) { vm.setI(FocusKeys.LIVE_SEC, it) }
                    Label("وحدة الحرارة")
                    Seg(listOf("°م مئوي" to 0, "°ف فهرنهايت" to 1), if (c.fahrenheit) 1 else 0) { vm.setB(FocusKeys.UNIT_F, it == 1) }
                }
            }
            item {
                Group("التنظيف", Ic.SPARKLE, C.accent) {
                    Label("اعتبر الملف «كبير» من")
                    Seg(listOf("50MB" to 50, "100MB" to 100, "250MB" to 250, "500MB" to 500), c.largeMb) { vm.setI(FocusKeys.LARGE_MB, it) }
                    Sw("حذف آمن بالكتابة فوق الملف", "أبطأ، بس يصعّب استرجاع الملف (مو مضمون على ذاكرة الفلاش)", vm.prefs.getB(FocusKeys.SECURE_DEFAULT, false)) { vm.setB(FocusKeys.SECURE_DEFAULT, it) }
                    Sw("تنظيف تلقائي آمن للملفات", "عند فتح التطبيق يمسح تلقائياً بس الصور المصغّرة (thumbnails) وملفات السجل (log). صورك وفيديواتك وملفاتك ما تنمس أبداً. ويطلع لك تقرير بالحجم المحذوف.", c.autoClean) { vm.setB(FocusKeys.AUTO_CLEAN, it) }
                    Sw("تسريع تلقائي عند فتح التطبيق", "يوقف الخلفية أول ما تفتح حارس الجهاز", c.autoBoostOpen) { vm.setB(FocusKeys.AUTO_BOOST_OPEN, it) }
                    Text("ما ينحذف أي ملف بدون ما تحدده وتأكد. مجلد Android (ملفات الألعاب والتطبيقات) ممنوع الحذف منه دائماً.", color = C.dim, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
            item {
                Group("وضع التركيز", Ic.GAMEPAD, C.danger) {
                    Text("الشبكة، الإشعارات، السطوع، الهيرتز، التبريد التلقائي والتطبيقات المستثناة.", color = C.dim, fontSize = 13.sp, lineHeight = 19.sp)
                    Gap(8.dp)
                    Ghost("افتح إعدادات وضع التركيز", color = C.gold, modifier = Modifier) { onFocus() }
                }
            }
            item { Gap(24.dp) }
        }
    }
}
