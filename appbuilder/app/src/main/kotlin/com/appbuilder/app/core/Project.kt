package com.appbuilder.app.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class SourceKind { ZIP, WEB_FILES, KOTLIN_APK, NONE }

data class AppPermission(val key: String, val label: String, val manifestName: String)

object PermissionCatalog {
    val all = listOf(
        AppPermission("camera", "الكاميرا", "android.permission.CAMERA"),
        AppPermission("microphone", "المايكروفون", "android.permission.RECORD_AUDIO"),
        AppPermission("location", "الموقع", "android.permission.ACCESS_FINE_LOCATION"),
        AppPermission("notifications", "الإشعارات", "android.permission.POST_NOTIFICATIONS"),
        AppPermission("storage", "الوسائط والملفات", "android.permission.READ_MEDIA_IMAGES"),
        AppPermission("vibrate", "الاهتزاز", "android.permission.VIBRATE")
    )

    /** فحص حقيقي لمحتوى الملفات المرفوعة لاكتشاف الصلاحيات التي يحتاجها الكود فعلاً. */
    fun detect(sourceFiles: List<File>): Set<String> {
        val found = mutableSetOf<String>()
        for (f in sourceFiles) {
            if (!f.isFile) continue
            if (f.length() > 2_000_000) continue // لا نفحص ملفات ضخمة (صور/فيديو) كنص
            val ext = f.extension.lowercase()
            if (ext !in setOf("html", "htm", "js", "css", "json")) continue
            val text = runCatching { f.readText() }.getOrNull() ?: continue
            if (Regex("geolocation", RegexOption.IGNORE_CASE).containsMatchIn(text)) found += "location"
            if (Regex("getUserMedia|navigator\\.mediaDevices", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
                found += "camera"; found += "microphone"
            }
            if (Regex("Notification\\s*\\(|requestPermission", RegexOption.IGNORE_CASE).containsMatchIn(text)) found += "notifications"
            if (Regex("vibrate", RegexOption.IGNORE_CASE).containsMatchIn(text)) found += "vibrate"
            if (Regex("<input[^>]+type=[\"']file[\"']", RegexOption.IGNORE_CASE).containsMatchIn(text)) found += "storage"
        }
        return found
    }
}

data class AppProject(
    val id: String,
    var projectName: String,
    var appName: String,
    var packageName: String,
    var sourceKind: SourceKind = SourceKind.NONE,
    var permissions: MutableSet<String> = mutableSetOf(),
    var versionCode: Int = 1,
    var versionName: String = "1.0.0",
    var updateCheckUrl: String = "",
    var updateMessageHtml: String = "",
    var lastBuiltApkPath: String? = null
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("projectName", projectName).put("appName", appName)
        .put("packageName", packageName).put("sourceKind", sourceKind.name)
        .put("permissions", JSONArray(permissions.toList()))
        .put("versionCode", versionCode).put("versionName", versionName)
        .put("updateCheckUrl", updateCheckUrl).put("updateMessageHtml", updateMessageHtml)
        .put("lastBuiltApkPath", lastBuiltApkPath ?: JSONObject.NULL)

    companion object {
        fun fromJson(o: JSONObject): AppProject {
            val perms = mutableSetOf<String>()
            val arr = o.optJSONArray("permissions")
            if (arr != null) for (i in 0 until arr.length()) perms.add(arr.getString(i))
            return AppProject(
                id = o.getString("id"),
                projectName = o.getString("projectName"),
                appName = o.getString("appName"),
                packageName = o.getString("packageName"),
                sourceKind = SourceKind.valueOf(o.optString("sourceKind", "NONE")),
                permissions = perms,
                versionCode = o.optInt("versionCode", 1),
                versionName = o.optString("versionName", "1.0.0"),
                updateCheckUrl = o.optString("updateCheckUrl", ""),
                updateMessageHtml = o.optString("updateMessageHtml", ""),
                lastBuiltApkPath = o.optString("lastBuiltApkPath", null).takeIf { !it.isNullOrBlank() }
            )
        }
    }
}

object ProjectStore {
    private fun root(ctx: Context, owner: String): File {
        val dir = File(ctx.filesDir, "projects/$owner")
        dir.mkdirs()
        return dir
    }

    private fun indexFile(ctx: Context, owner: String) = File(root(ctx, owner), "index.json")

    fun list(ctx: Context, owner: String): List<AppProject> {
        val f = indexFile(ctx, owner)
        if (!f.exists()) return emptyList()
        val arr = JSONArray(f.readText())
        return (0 until arr.length()).map { AppProject.fromJson(arr.getJSONObject(it)) }
    }

    fun save(ctx: Context, owner: String, project: AppProject) {
        val f = indexFile(ctx, owner)
        val arr = if (f.exists()) JSONArray(f.readText()) else JSONArray()
        var replaced = false
        for (i in 0 until arr.length()) {
            if (arr.getJSONObject(i).getString("id") == project.id) {
                arr.put(i, project.toJson()); replaced = true; break
            }
        }
        if (!replaced) arr.put(project.toJson())
        f.writeText(arr.toString())
    }

    fun newProject(name: String): AppProject = AppProject(
        id = UUID.randomUUID().toString().take(8),
        projectName = name,
        appName = name,
        packageName = "com.mybuild." + name.lowercase().replace(Regex("[^a-z0-9]"), "")
    )

    fun projectFilesDir(ctx: Context, owner: String, project: AppProject): File {
        val dir = File(root(ctx, owner), "${project.id}/files")
        dir.mkdirs()
        return dir
    }

    fun iconFile(ctx: Context, owner: String, project: AppProject): File =
        File(root(ctx, owner), "${project.id}/icon.png")

    fun outputDir(ctx: Context, owner: String, project: AppProject): File {
        val dir = File(root(ctx, owner), "${project.id}/output")
        dir.mkdirs()
        return dir
    }
}
