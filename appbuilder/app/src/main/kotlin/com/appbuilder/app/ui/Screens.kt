package com.appbuilder.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.appbuilder.app.core.*
import java.io.File

@Composable
fun AuthScreen(model: AppModel) {
    var isSignUp by remember { mutableStateOf(true) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val error by model.authError.collectAsState()

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("منشئ التطبيقات", fontSize = 28.sp, fontWeight = FontWeight700)
        Spacer(Modifier.height(32.dp))
        OutlinedTextField(username, { username = it; model.authError.value = null }, label = { Text("اسم المستخدم") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(password, { password = it; model.authError.value = null }, label = { Text("كلمة المرور") },
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error!!, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(20.dp))
        Button(onClick = { if (isSignUp) model.signUp(username, password) else model.logIn(username, password) },
            modifier = Modifier.fillMaxWidth()) {
            Text(if (isSignUp) "إنشاء حساب" else "تسجيل الدخول")
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { isSignUp = !isSignUp }) {
            Text(if (isSignUp) "لديك حساب؟ سجّل الدخول" else "حساب جديد؟ أنشئ واحداً")
        }
    }
}

val FontWeight700 = androidx.compose.ui.text.font.FontWeight.Bold

@Composable
fun HomeScreen(model: AppModel) {
    val tab by model.tab.collectAsState()
    val project by model.openProject.collectAsState()

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(tab == Tab.BROWSE, { model.tab.value = Tab.BROWSE; model.openProject.value = null },
                    icon = { Icon(Icons.Filled.Home, null) }, label = { Text("التصفح") })
                NavigationBarItem(tab == Tab.PROJECTS, { model.tab.value = Tab.PROJECTS; model.openProject.value = null },
                    icon = { Icon(Icons.Filled.List, null) }, label = { Text("المشاريع") })
                NavigationBarItem(tab == Tab.ACCOUNT, { model.tab.value = Tab.ACCOUNT; model.openProject.value = null },
                    icon = { Icon(Icons.Filled.Person, null) }, label = { Text("الحساب") })
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                project != null -> ProjectDetailScreen(model, project!!) { model.openProject.value = null }
                tab == Tab.BROWSE -> BrowseTab()
                tab == Tab.PROJECTS -> ProjectsTab(model)
                tab == Tab.ACCOUNT -> AccountTab(model)
            }
        }
    }
}

@Composable
fun BrowseTab() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("لا يوجد تصفحات", color = Color.Gray)
    }
}

@Composable
fun AccountTab(model: AppModel) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Text("الحساب", fontSize = 22.sp, fontWeight = FontWeight700)
        Spacer(Modifier.height(16.dp))
        Text("المستخدم: ${UserStore.currentUser(ctx) ?: ""}")
        Spacer(Modifier.height(24.dp))
        Button(onClick = { model.logOut() }) { Text("تسجيل الخروج") }
    }
}

@Composable
fun ProjectsTab(model: AppModel) {
    val projects by model.projects.collectAsState()
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("المشاريع", fontSize = 22.sp, fontWeight = FontWeight700)
            Button(onClick = { showCreate = true }) { Text("+ مشروع جديد") }
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn {
            items(projects) { p ->
                Card(onClick = { model.openProject.value = p }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(p.appName, fontWeight = FontWeight700)
                        Text(p.packageName, fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("اسم المشروع") },
            text = { OutlinedTextField(newName, { newName = it }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) { model.createProject(newName); newName = "" }
                    showCreate = false
                }) { Text("إنشاء") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("إلغاء") } }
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null) }
            Text(project.projectName, fontSize = 20.sp, fontWeight = FontWeight700)
        }

        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("معلومات التطبيق", fontWeight = FontWeight700)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(appName, { appName = it }, label = { Text("اسم التطبيق") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(packageName, { packageName = it }, label = { Text("اسم الحزمة (applicationId)") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                val iconFile = model.iconFile(project)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (iconFile.exists()) {
                        val bmp = remember(iconFile.lastModified()) { android.graphics.BitmapFactory.decodeFile(iconFile.path) }
                        bmp?.let {
                            Image(it.asImageBitmap(), null, modifier = Modifier.size(56.dp))
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { iconPicker.launch("image/*") }) { Text("اختيار أيقونة من المعرض") }
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    project.appName = appName; project.packageName = packageName
                    model.updateProject(project)
                }) { Text("حفظ") }
            }
        }

        Spacer(Modifier.height(16.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("ملفات التطبيق", fontWeight = FontWeight700)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { zipPicker.launch(arrayOf("application/zip")) }, modifier = Modifier.fillMaxWidth()) {
                    Text("رفع ملف ZIP وفكّه")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { webFilesPicker.launch(arrayOf("text/html", "text/css", "text/javascript", "application/javascript", "application/json", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
                    Text("رفع HTML + CSS + JS")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive")) }, modifier = Modifier.fillMaxWidth()) {
                    Text("رفع APK جاهز لإعادة تسميته")
                }
                Spacer(Modifier.height(8.dp))
                Text("نوع المصدر الحالي: ${project.sourceKind}", fontSize = 12.sp, color = Color.Gray)
            }
        }

        Spacer(Modifier.height(16.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("الصلاحيات", fontWeight = FontWeight700)
                Spacer(Modifier.height(4.dp))
                Text("مكتشَفة تلقائياً من ملفاتك + يمكنك التعديل يدوياً", fontSize = 12.sp, color = Color.Gray)
                Spacer(Modifier.height(8.dp))
                PermissionCatalog.all.forEach { perm ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(perm.label)
                        Switch(checked = perm.key in project.permissions, onCheckedChange = { model.togglePermission(project, perm.key) })
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("التحديثات عن بعد", fontWeight = FontWeight700)
                Spacer(Modifier.height(4.dp))
                Text("يحتاج سيرفر حقيقي يستضيف ملف نسخة/تحديث — غير مفعّل بعد في هذه النسخة المحلية.", fontSize = 12.sp, color = Color.Gray)
                var updateUrl by remember(project.id) { mutableStateOf(project.updateCheckUrl) }
                OutlinedTextField(updateUrl, { updateUrl = it }, label = { Text("رابط فحص التحديث (اختياري)") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Button(onClick = { project.updateCheckUrl = updateUrl; model.updateProject(project) }) { Text("حفظ") }
            }
        }

        Spacer(Modifier.height(20.dp))
        Button(onClick = { showBuild = true }, modifier = Modifier.fillMaxWidth()) {
            Text("اكملت المعلومات — الانتقال للتقارير والإنشاء")
        }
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
        title = { Text("التقارير والإنشاء — النسخة + APK") },
        text = {
            Column {
                Box(
                    Modifier.fillMaxWidth().height(260.dp)
                        .background(Color.Black)
                        .padding(10.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Column {
                        log.lines.forEach { line ->
                            Text(line, color = Color(0xFF00FF66), fontSize = 12.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                        }
                        if (log.running) Text("...", color = Color(0xFF00FF66), fontSize = 12.sp)
                    }
                }
                if (log.error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(log.error!!, color = MaterialTheme.colorScheme.error)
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
                }) { Text("تثبيت الآن") }
            } else {
                TextButton(onClick = {}, enabled = false) { Text(if (log.running) "جارٍ البناء…" else "") }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (!log.running) { model.buildLog.value = BuildLog(); onClose() } }) { Text("إغلاق") }
        }
    )
}
