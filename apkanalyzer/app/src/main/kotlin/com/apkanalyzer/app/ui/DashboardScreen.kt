package com.apkanalyzer.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import com.apkanalyzer.app.core.ApkInfo
import com.apkanalyzer.app.engine.Fmt

@Composable
fun DashboardScreen(vm: AppModel, onBrowse: () -> Unit, onInstall: (java.io.File) -> Unit) {
    val info = vm.info
    Box(Modifier.fillMaxSize().background(C.bg)) {
        LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.clip(RoundedCornerShape(14.dp)).background(C.red.copy(alpha = 0.18f)).size(54.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("APK", color = C.red, fontWeight = FontWeight.Black, fontSize = 12.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(info?.label ?: "—", color = C.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(info?.packageName ?: "—", color = C.dim, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
            info ?: return@LazyColumn
            item {
                Card {
                    Row(Modifier.fillMaxWidth()) {
                        Stat(t("الإصدار", "Version"), "${info.versionName ?: "?"} (${info.versionCode})", Modifier.weight(1f))
                        Stat(t("أدنى SDK", "Min SDK"), "${info.minSdk}", Modifier.weight(1f))
                        Stat(t("مستهدف SDK", "Target SDK"), "${info.targetSdk}", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Stat(t("حجم الملف", "File size"), Fmt.bytes(info.fileSizeBytes), Modifier.weight(1f))
                        Stat(t("ملفات dex", "dex files"), "${info.dexFiles.size}", Modifier.weight(1f))
                        Stat(t("التوقيع الأصلي", "Original signature"), info.signatureSha256?.take(17) ?: "—", Modifier.weight(1f))
                    }
                }
            }
            item {
                Card {
                    H(t("الصلاحيات (${info.permissions.size})", "Permissions (${info.permissions.size})"))
                    Spacer(Modifier.height(8.dp))
                    if (info.permissions.isEmpty()) Dim(t("بدون صلاحيات", "No permissions"))
                    else LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(info.permissions) { p ->
                            Text(
                                p.substringAfterLast('.'), color = C.text, fontSize = 11.sp,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(C.card2).padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            item {
                Card {
                    H(t("المكوّنات", "Components"))
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Stat(t("أنشطة", "Activities"), "${info.activities.size}", Modifier.weight(1f))
                        Stat(t("خدمات", "Services"), "${info.services.size}", Modifier.weight(1f))
                        Stat(t("مستقبِلات", "Receivers"), "${info.receivers.size}", Modifier.weight(1f))
                        Stat(t("موفّرو بيانات", "Providers"), "${info.providers.size}", Modifier.weight(1f))
                    }
                }
            }
            item {
                Card {
                    H(t("الشفرة (dex)", "Code (dex)"))
                    Spacer(Modifier.height(8.dp))
                    info.dexFiles.forEach { d ->
                        val n = vm.dexClassCounts[d]
                        Dim(if (n != null) "$d — $n " + t("صنف", "classes") else d)
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { vm.disassembleAll() },
                        enabled = !vm.busy,
                        colors = ButtonDefaults.buttonColors(containerColor = C.card2),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (vm.disassembled) t("أعد التفكيك", "Re-disassemble") else t("فكّك الشفرة إلى smali", "Disassemble code to smali"), color = C.text) }
                }
            }
            item {
                Button(onClick = onBrowse, colors = ButtonDefaults.buttonColors(containerColor = C.card2), modifier = Modifier.fillMaxWidth()) {
                    Text(t("تصفّح كل الملفات (${vm.entries.size})", "Browse all files (${vm.entries.size})"), color = C.text)
                }
            }
            item {
                Button(
                    onClick = { vm.rebuildAndSign(onInstall) },
                    enabled = !vm.busy,
                    colors = ButtonDefaults.buttonColors(containerColor = C.red),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(t("أعد البناء ووقّع وثبّت", "Rebuild, sign & install"), fontWeight = FontWeight.Bold) }
            }
            item {
                Dim(t(
                    "التوقيع الجديد مختلف عن توقيع المطوّر الأصلي. إذا التطبيق مثبّت أصلاً بتوقيع آخر، لازم تحذفه قبل تثبيت النسخة المعدّلة.",
                    "The new signature differs from the original developer's. If the app is already installed with a different signature, uninstall it first before installing the modified build.",
                ))
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
        vm.error?.let { msg ->
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp).background(C.red.copy(alpha = 0.18f), RoundedCornerShape(14.dp)).padding(12.dp)) {
                Text(msg, color = C.red, fontSize = 12.sp)
            }
        }
        if (vm.busy) {
            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xCC000000)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    androidx.compose.material3.CircularProgressIndicator(color = C.red)
                    Spacer(Modifier.height(10.dp))
                    Text(vm.busyText, color = C.text, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, color = C.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(label, color = C.dim, fontSize = 10.sp)
    }
}
