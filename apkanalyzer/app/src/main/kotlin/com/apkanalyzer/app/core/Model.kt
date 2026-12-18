package com.apkanalyzer.app.core

/** Everything shown on the dashboard — every field is read from the real APK, nothing invented. */
data class ApkInfo(
    val label: String,
    val packageName: String,
    val versionName: String?,
    val versionCode: Long,
    val minSdk: Int,
    val targetSdk: Int,
    val permissions: List<String>,
    val activities: List<String>,
    val services: List<String>,
    val receivers: List<String>,
    val providers: List<String>,
    val signatureSha256: String?,
    val fileSizeBytes: Long,
    val dexFiles: List<String>,
)

/** One entry in the extracted-file browser. */
data class FsEntry(
    val relPath: String,
    val isDir: Boolean,
    val sizeBytes: Long,
)

enum class FileKind { TEXT, SMALI, IMAGE, BINARY_XML, BINARY }

fun kindOf(relPath: String): FileKind {
    val name = relPath.substringAfterLast('/').lowercase()
    val ext = name.substringAfterLast('.', "")
    return when {
        ext == "smali" -> FileKind.SMALI
        ext in setOf("png", "jpg", "jpeg", "webp", "gif", "bmp") -> FileKind.IMAGE
        name == "androidmanifest.xml" -> FileKind.BINARY_XML
        ext == "xml" && !relPath.startsWith("assets/") && !relPath.startsWith("res/raw") -> FileKind.BINARY_XML
        ext in setOf(
            "txt", "json", "md", "properties", "cfg", "ini", "yaml", "yml", "html", "htm",
            "js", "css", "java", "kt", "gradle", "pro", "csv", "sql", "sh", "mf", "rsa", "sf",
        ) -> FileKind.TEXT
        else -> FileKind.BINARY
    }
}
