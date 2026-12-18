package com.appbuilder.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.appbuilder.app.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

enum class Screen { AUTH, HOME }
enum class Tab { BROWSE, PROJECTS, ACCOUNT }

data class BuildLog(val lines: List<String> = emptyList(), val running: Boolean = false, val resultApk: File? = null, val error: String? = null)

class AppModel(app: Application) : AndroidViewModel(app) {

    private val ctx get() = getApplication<Application>()

    val screen = MutableStateFlow(if (UserStore.currentUser(ctx) != null) Screen.HOME else Screen.AUTH)
    val authError = MutableStateFlow<String?>(null)
    val tab = MutableStateFlow(Tab.PROJECTS)
    val projects = MutableStateFlow<List<AppProject>>(emptyList())
    val openProject = MutableStateFlow<AppProject?>(null)
    val buildLog = MutableStateFlow(BuildLog())

    init { refreshProjects() }

    private fun owner() = UserStore.currentUser(ctx) ?: "guest"

    fun refreshProjects() {
        projects.value = ProjectStore.list(ctx, owner())
    }

    fun signUp(username: String, password: String) {
        val r = UserStore.signUp(ctx, username, password)
        if (r.ok) { screen.value = Screen.HOME; refreshProjects() } else authError.value = r.message
    }

    fun logIn(username: String, password: String) {
        val r = UserStore.logIn(ctx, username, password)
        if (r.ok) { screen.value = Screen.HOME; refreshProjects() } else authError.value = r.message
    }

    fun logOut() {
        UserStore.logOut(ctx)
        screen.value = Screen.AUTH
        openProject.value = null
    }

    fun createProject(name: String) {
        val p = ProjectStore.newProject(name)
        ProjectStore.save(ctx, owner(), p)
        refreshProjects()
        openProject.value = p
    }

    fun updateProject(p: AppProject) {
        ProjectStore.save(ctx, owner(), p)
        refreshProjects()
        if (openProject.value?.id == p.id) openProject.value = p
    }

    fun projectFilesDir(p: AppProject): File = ProjectStore.projectFilesDir(ctx, owner(), p)
    fun iconFile(p: AppProject): File = ProjectStore.iconFile(ctx, owner(), p)

    fun saveIcon(p: AppProject, uri: Uri) {
        IconUtil.cropAndSave(ctx, uri, iconFile(p))
        updateProject(p)
    }

    fun ingestZip(p: AppProject, uri: Uri) {
        val n = FileIngest.extractZip(ctx, uri, projectFilesDir(p))
        p.sourceKind = SourceKind.ZIP
        detectPermissions(p)
        updateProject(p)
        authError.value = if (n > 0) null else "الملف المضغوط فارغ أو تعذر فكّه"
    }

    fun ingestWebFiles(p: AppProject, uris: List<Uri>) {
        FileIngest.copyFiles(ctx, uris, projectFilesDir(p))
        p.sourceKind = SourceKind.WEB_FILES
        detectPermissions(p)
        updateProject(p)
    }

    private val rebrandSource = MutableStateFlow<File?>(null)
    fun ingestApk(p: AppProject, uri: Uri) {
        val dest = File(projectFilesDir(p), "uploaded.apk")
        if (FileIngest.copySingleFile(ctx, uri, dest)) {
            p.sourceKind = SourceKind.KOTLIN_APK
            rebrandSource.value = dest
            updateProject(p)
        }
    }

    private fun detectPermissions(p: AppProject) {
        val files = projectFilesDir(p).walkTopDown().toList()
        val detected = PermissionCatalog.detect(files)
        p.permissions.addAll(detected)
    }

    fun togglePermission(p: AppProject, key: String) {
        if (key in p.permissions) p.permissions.remove(key) else p.permissions.add(key)
        updateProject(p)
    }

    fun startBuild(p: AppProject) {
        buildLog.value = BuildLog(lines = listOf("بدء البناء الحقيقي…"), running = true)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                appendLog("فحص نوع المصدر: ${p.sourceKind}")
                Thread.sleep(600)
                val apk: File = when (p.sourceKind) {
                    SourceKind.ZIP, SourceKind.WEB_FILES -> {
                        ApkBuilder.buildFromWeb(ctx, p, projectFilesDir(p), iconFile(p).takeIf { it.exists() }) { step ->
                            appendLog(step.label + " …")
                            Thread.sleep(900)
                        }
                    }
                    SourceKind.KOTLIN_APK -> {
                        val src = rebrandSource.value ?: File(projectFilesDir(p), "uploaded.apk")
                        if (!src.exists()) throw ApkBuilder.BuildException("لم يتم رفع ملف APK")
                        val info = readOldApkInfo(src)
                        ApkBuilder.rebrandUploadedApk(
                            ctx, p, src, iconFile(p).takeIf { it.exists() },
                            oldPackageName = info.first, oldLabel = info.second, oldVersionName = info.third
                        ) { step ->
                            appendLog(step.label + " …")
                            Thread.sleep(900)
                        }
                    }
                    SourceKind.NONE -> throw ApkBuilder.BuildException("لم ترفع أي ملفات بعد")
                }
                p.lastBuiltApkPath = apk.path
                updateProject(p)
                appendLog("تم بنجاح: ${apk.name}")
                buildLog.value = buildLog.value.copy(running = false, resultApk = apk)
            } catch (e: Exception) {
                appendLog("فشل: ${e.message}")
                buildLog.value = buildLog.value.copy(running = false, error = e.message)
            }
        }
    }

    private fun appendLog(line: String) {
        buildLog.value = buildLog.value.copy(lines = buildLog.value.lines + line)
    }

    private fun readOldApkInfo(apk: File): Triple<String, String, String> {
        return try {
            val pm = ctx.packageManager
            val flags = android.content.pm.PackageManager.GET_META_DATA
            val info = pm.getPackageArchiveInfo(apk.path, flags)
            if (info != null) {
                info.applicationInfo?.sourceDir = apk.path
                info.applicationInfo?.publicSourceDir = apk.path
                val label = info.applicationInfo?.let { pm.getApplicationLabel(it).toString() } ?: ""
                Triple(info.packageName ?: "", label, info.versionName ?: "")
            } else Triple("", "", "")
        } catch (e: Exception) {
            Triple("", "", "")
        }
    }
}
