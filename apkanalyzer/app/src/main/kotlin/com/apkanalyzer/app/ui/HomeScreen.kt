package com.apkanalyzer.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(onPick: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(C.bg).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.clip(CircleShape).background(C.red.copy(alpha = 0.16f)).size(96.dp),
            contentAlignment = Alignment.Center,
        ) { Text("APK", color = C.red, fontWeight = FontWeight.Black, fontSize = 20.sp) }
        Spacer(Modifier.height(20.dp))
        Text(t("محرر APK", "APK Editor"), color = C.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            t(
                "ارفع ملف APK: يفكّ ملفاته، يعرض صلاحياته ومكوناته الحقيقية، ويفكّك شفرته إلى smali قابل للتعديل. عدّل، وأعد البناء والتوقيع لتثبيته على جهازك.",
                "Upload an APK: it unpacks its files, shows its real permissions and components, and disassembles its code to editable smali. Edit, then rebuild and sign to install.",
            ),
            color = C.dim, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp),
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onPick,
            colors = ButtonDefaults.buttonColors(containerColor = C.red),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(0.8f).height(52.dp),
        ) { Text(t("اختر ملف APK", "Choose an APK file"), fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(18.dp))
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(C.card2).clickable { L.current = if (L.current == Lang.AR) Lang.EN else Lang.AR }
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) { Text(if (L.current == Lang.AR) "English" else "العربية", color = C.dim, fontSize = 12.sp) }
        Spacer(Modifier.height(24.dp))
        Column(Modifier.background(C.card2, RoundedCornerShape(14.dp)).padding(14.dp)) {
            Text(t("ما يسويه هذا التطبيق:", "What this does:"), color = C.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            listOf(
                t("يفكّ APK ويعرض ملفاته الحقيقية.", "Unpacks a real APK and lists its real files."),
                t("يقرأ الصلاحيات والمكوّنات عبر نظام أندرويد نفسه.", "Reads permissions/components via Android's own package parser."),
                t("يفكّك الكود إلى smali حقيقي قابل للتعديل (باكسمالي).", "Disassembles code to real, editable smali (baksmali)."),
                t("يعيد البناء والتوقيع بمفتاح محلي جديد — لا يمكن إبقاء توقيع المطوّر الأصلي.", "Rebuilds and re-signs with a new local key — the original developer's signature cannot be kept."),
                t("لا يفك أي تشفير DRM أو حماية ألعاب أو تطبيقات مدفوعة.", "Does not break DRM, paid-app protections, or game anti-cheat."),
            ).forEach { Text("• $it", color = C.dim, fontSize = 11.sp) }
        }
    }
}
