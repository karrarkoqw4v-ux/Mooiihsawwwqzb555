package com.appbuilder.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.appbuilder.app.core.*
import java.io.File

private val fieldColors: TextFieldColors
    @Composable get() = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
        focusedBorderColor = C.accentEnd, unfocusedBorderColor = C.line,
        focusedLabelColor = C.dim, unfocusedLabelColor = C.dim,
        cursorColor = C.accentEnd
    )

@Composable
fun AuthScreen(model: AppModel) {
    var isSignUp by remember { mutableStateOf(true) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val error by model.authError.collectAsState()

    Box(Modifier.fillMaxSize().background(C.bgGradient)) {
        Column(
            Modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)).background(C.gradient), contentAlignment = Alignment.Center) {
                Text("✦", fontSize = 30.sp, color = Color.White)
            }
            Spacer(Modifier.height(20.dp))
            Text("منشئ التطبيقات", fontSize = 26.sp, fontWeight = FontWeight700, color = Color.White)
            Spacer(Modifier.height(6.dp))
            Text("حوّل أفكارك إلى تطبيقات حقيقية خلال دقائق", fontSize = 13.sp, color = C.dim)
            Spacer(Modifier.height(32.dp))
            OutlinedTextField(username, { username = it; model.authError.value = null }, label = { Text("اسم المستخدم") },
                colors = fieldColors, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(password, { password = it; model.authError.value = null }, label = { Text("كلمة المرور") },
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                colors = fieldColors, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(error!!, color = C.accentEnd, fontSize = 13.sp)
            }
            Spacer(Modifier.height(20.dp))
            GradientButton(
                if (isSignUp) "إنشاء حساب" else "تسجيل الدخول",
                modifier = Modifier.fillMaxWidth()
            ) { if (isSignUp) model.signUp(username, password) else model.logIn(username, password) }
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = { isSignUp = !isSignUp }) {
                Text(if (isSignUp) "لديك حساب؟ سجّل الدخول" else "حساب جديد؟ أنشئ واحداً", color = C.dim)
            }
        }
    }
}

val FontWeight700 = androidx.compose.ui.text.font.FontWeight.Bold

@Composable
fun HomeScreen(model: AppModel) {
    val tab by model.tab.collectAsState()
    val project by model.openProject.collectAsState()
    val haptic = LocalHapticFeedback.current

    Scaffold(
        containerColor = C.bg,
        bottomBar = {
            FloatingTabBar(
                tabs = listOf(
                    Triple(Tab.BROWSE, Icons.Filled.Home, "التصفح"),
                    Triple(Tab.PROJECTS, Icons.Filled.List, "المشاريع"),
                    Triple(Tab.ACCOUNT, Icons.Filled.Person, "الحساب")
                ),
                selected = tab,
                onSelect = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    model.tab.value = it; model.openProject.value = null
                }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize().background(C.bgGradient)) {
            AnimatedContent(
                targetState = project to tab,
                transitionSpec = { (fadeIn(tween(220)) togetherWith fadeOut(tween(160))) },
                label = "nav"
            ) { (proj, t) ->
                when {
                    proj != null -> ProjectDetailScreen(model, proj) { model.openProject.value = null }
                    t == Tab.BROWSE -> BrowseTab()
                    t == Tab.PROJECTS -> ProjectsTab(model)
                    t == Tab.ACCOUNT -> AccountTab(model)
                }
            }
        }
    }
}

/**
 * شريط تنقّل عائم بسلوك آبل: مؤشر (pill) واحد ينزلق فعلياً بين الأزرار بحركة نابضة
 * (spring) بدل القفز المباشر، تماماً كتبويبات iOS الزجاجية — وليس مجرد تغيير لون ثابت.
 */
@Composable
private fun FloatingTabBar(
    tabs: List<Triple<Tab, androidx.compose.ui.graphics.vector.ImageVector, String>>,
    selected: Tab,
    onSelect: (Tab) -> Unit
) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 50.dp, vertical = 22.dp)) {
        var barWidthPx by remember { mutableStateOf(0) }
        val density = androidx.compose.ui.platform.LocalDensity.current
        val selectedIndex = tabs.indexOfFirst { it.first == selected }.coerceAtLeast(0)
        val slotWidth = if (barWidthPx > 0) with(density) { (barWidthPx / tabs.size).toDp() } else 0.dp
        val indicatorOffset by animateDpAsStateSpring(slotWidth * selectedIndex)

        Row(
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { barWidthPx = it.size.width }
                .clip(RoundedCornerShape(32.dp))
                .background(Color(0xCC140A30))
                .padding(6.dp)
        ) {
            Box(Modifier.fillMaxWidth().height(52.dp)) {
                if (slotWidth > 0.dp) {
                    Box(
                        Modifier
                            .offset(x = indicatorOffset)
                            .width(slotWidth)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(26.dp))
                            .background(C.gradient)
                    )
                }
                Row(Modifier.fillMaxSize()) {
                    tabs.forEach { (t, icon, label) ->
                        val isSelected = t == selected
                        Column(
                            Modifier.weight(1f).fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null
                                ) { onSelect(t) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(icon, null, tint = if (isSelected) Color.White else C.dim, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.height(2.dp))
                            Text(label, fontSize = 10.sp, color = if (isSelected) Color.White else C.dim)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun animateDpAsStateSpring(target: androidx.compose.ui.unit.Dp) =
    androidx.compose.animation.core.animateDpAsState(
        target,
        androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
        ),
        label = "tabIndicator"
    )

@Composable
fun BrowseTab() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("لا يوجد تصفحات", color = C.dim)
    }
}

@Composable
fun AccountTab(model: AppModel) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Spacer(Modifier.height(32.dp))
        Text("الحساب", fontSize = 22.sp, fontWeight = FontWeight700, color = Color.White)
        Spacer(Modifier.height(16.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(50)).background(C.gradient))
                Spacer(Modifier.width(12.dp))
                Text(UserStore.currentUser(ctx) ?: "", color = Color.White, fontWeight = FontWeight700)
            }
        }
        Spacer(Modifier.height(24.dp))
        GradientButton("تسجيل الخروج", modifier = Modifier.fillMaxWidth()) { model.logOut() }
    }
}

@Composable
fun ProjectsTab(model: AppModel) {
    val projects by model.projects.collectAsState()
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("مشاريعي", fontSize = 22.sp, fontWeight = FontWeight700, color = Color.White)
        Spacer(Modifier.height(16.dp))
        if (projects.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                Text("لا توجد مشاريع بعد — أنشئ أول واحد", color = C.dim)
            }
        }
        LazyColumn {
            items(projects) { p ->
                GlassCard(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp)
                        .clickable { model.openProject.value = p }
                ) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(C.gradient), contentAlignment = Alignment.Center) {
                            Text("📱", fontSize = 20.sp)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.appName, fontWeight = FontWeight700, color = Color.White)
                            Text(p.packageName, fontSize = 12.sp, color = C.dim)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        GradientButton("+ مشروع جديد", modifier = Modifier.fillMaxWidth()) { showCreate = true }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = C.card,
            title = { Text("اسم المشروع", color = Color.White) },
            text = { OutlinedTextField(newName, { newName = it }, colors = fieldColors, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) { model.createProject(newName); newName = "" }
                    showCreate = false
                }) { Text("إنشاء", color = C.accentEnd) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("إلغاء", color = C.dim) } }
        )
    }
}

@Composable
fun ProjectDetailScreen(model: AppModel, project: AppProject, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var appName by remember(project.id) { mutableStateOf(project.appName) }
    var packageName by remember(project.id) { mutableStateOf(project.packageName) }
    var showBuild by remember { mutableStateOf(false) }

    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { model.saveIcon(project, it) }
    }
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { model.ingestZip(project, it) }
    }
    val webFilesPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) model.ingestWebFiles(project, uris)
    }
    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { model.ingestApk(project, it) }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null, tint = Color.White) }
            Text(project.projectName, fontSize = 20.sp, fontWeight = FontWeight700, color = Color.White)
        }

        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("معلومات التطبيق", fontWeight = FontWeight700, color = Color.White)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(appName, { appName = it }, label = { Text("اسم التطبيق") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(packageName, { packageName = it }, label = { Text("اسم الحزمة (applicationId)") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                val iconFile = model.iconFile(project)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (iconFile.exists()) {
                        val bmp = remember(iconFile.lastModified()) { android.graphics.BitmapFactory.decodeFile(iconFile.path) }
                        bmp?.let {
                            Image(it.asImageBitmap(), null, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)))
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { iconPicker.launch("image/*") },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) { Text("اختيار أيقونة من المعرض") }
                }
                Spacer(Modifier.height(10.dp))
                GradientButton("حفظ", modifier = Modifier.fillMaxWidth()) {
                    project.appName = appName; project.packageName = packageName
                    model.updateProject(project)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("ملفات التطبيق", fontWeight = FontWeight700, color = Color.White)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { zipPicker.launch(arrayOf("application/zip")) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                    Text("رفع ملف ZIP وفكّه")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { webFilesPicker.launch(arrayOf("text/html", "text/css", "text/javascript", "application/javascript", "application/json", "*/*")) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                    Text("رفع HTML + CSS + JS")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive")) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                    Text("رفع APK جاهز لإعادة تسميته")
                }
                Spacer(Modifier.height(8.dp))
                Text("نوع المصدر الحالي: ${project.sourceKind}", fontSize = 12.sp, color = C.dim)
            }
        }

        Spacer(Modifier.height(16.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("الصلاحيات", fontWeight = FontWeight700, color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text("مكتشَفة تلقائياً من ملفاتك + يمكنك التعديل يدوياً", fontSize = 12.sp, color = C.dim)
                Spacer(Modifier.height(8.dp))
                PermissionCatalog.all.forEach { perm ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(perm.label, color = Color.White)
                        Switch(checked = perm.key in project.permissions, onCheckedChange = { model.togglePermission(project, perm.key) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = C.accentEnd))
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("التحديثات عن بعد", fontWeight = FontWeight700, color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text("يحتاج سيرفر حقيقي يستضيف ملف نسخة/تحديث — غير مفعّل بعد في هذه النسخة المحلية.", fontSize = 12.sp, color = C.dim)
                var updateUrl by remember(project.id) { mutableStateOf(project.updateCheckUrl) }
                OutlinedTextField(updateUrl, { updateUrl = it }, label = { Text("رابط فحص التحديث (اختياري)") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                GradientButton("حفظ", modifier = Modifier.fillMaxWidth()) { project.updateCheckUrl = updateUrl; model.updateProject(project) }
            }
        }

        Spacer(Modifier.height(20.dp))
        GradientButton("اكملت المعلومات — الانتقال للتقارير والإنشاء", modifier = Modifier.fillMaxWidth()) { showBuild = true }
        Spacer(Modifier.height(24.dp))
    }

    if (showBuild) {
        BuildDialog(model, project) { showBuild = false }
    }
}

@Composable
fun BuildDialog(model: AppModel, project: AppProject, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val log by model.buildLog.collectAsState()

    LaunchedEffect(Unit) {
        if (!log.running && log.resultApk == null) model.startBuild(project)
    }

    AlertDialog(
        onDismissRequest = { if (!log.running) onClose() },
        containerColor = C.card,
        title = { Text("التقارير والإنشاء — النسخة + APK", color = Color.White) },
        text = {
            Column {
                Box(
                    Modifier.fillMaxWidth().height(260.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .padding(10.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Column {
                        log.lines.forEach { line ->
                            Text(line, color = Color(0xFF2DFFB3), fontSize = 12.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                        }
                        if (log.running) Text("▌", color = Color(0xFF2DFFB3), fontSize = 12.sp)
                    }
                }
                if (log.error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(log.error!!, color = C.accentEnd)
                }
            }
        },
        confirmButton = {
            if (log.resultApk != null) {
                TextButton(onClick = {
                    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", log.resultApk!!)
                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/vnd.android.package-archive")
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    ctx.startActivity(intent)
                }) { Text("تثبيت الآن", color = C.accentEnd, fontWeight = FontWeight700) }
            } else {
                TextButton(onClick = {}, enabled = false) { Text(if (log.running) "جارٍ البناء…" else "", color = C.dim) }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (!log.running) { model.buildLog.value = BuildLog(); onClose() } }) { Text("إغلاق", color = C.dim) }
        }
    )
}
