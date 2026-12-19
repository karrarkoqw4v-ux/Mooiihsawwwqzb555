package com.devicecare.app.engine

enum class JunkType(val title: String, val preselect: Boolean) {
    TEMP("ملفات مؤقتة", true),
    PARTIAL("تنزيلات ناقصة", true),
    THUMBS("صور مصغّرة مخزنة", true),
    TRASH("سلة محذوفات", true),
    LOG("ملفات سجل", true),
    RISKY("ملفات مشبوهة", false),
    APK("ملفات APK متروكة", false),
    EMPTY_DIR("مجلدات فارغة", true),
    DUPLICATE("ملفات مكررة", false),
    LARGE("ملفات كبيرة", false),
}

/** Decides what kind of leftover a file is from its path alone. */
object JunkClassifier {
    private val TEMP_EXT = setOf("tmp", "temp", "cache", "bak", "old", "chk", "dmp")
    private val PARTIAL_EXT = setOf("crdownload", "part", "partial", "download", "opdownload")
    private val RISKY_EXT = setOf("exe", "scr", "bat", "cmd", "vbs", "msi", "com", "pif", "lnk", "jar")
    private val DOC_EXT = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "jpg", "jpeg", "png", "gif", "mp4", "mp3", "txt", "zip", "rar")
    private val TRASH_DIRS = setOf(".trash", ".trashed", "lost.dir", ".recycle", "recycle", ".rubbish", "recyclebin")
    private val THUMB_DIRS = setOf(".thumbnails", "thumbnails", ".thumbs", ".thumbcache", "thumbs")
    const val LARGE_BYTES = 100L * 1024 * 1024
    /** User-adjustable (settings); defaults to [LARGE_BYTES]. */
    @Volatile var largeBytes = LARGE_BYTES

    /** Paths that must never be touched, relative to the storage root. */
    fun isProtected(relPath: String): Boolean {
        val p = relPath.trim('/').lowercase()
        if (p.isEmpty()) return true
        val top = p.substringBefore('/')
        return top == "android"
    }

    private fun ext(name: String): String =
        if ('.' in name) name.substringAfterLast('.').lowercase() else ""

    private fun inDir(relPath: String, names: Set<String>): Boolean =
        relPath.lowercase().split('/').dropLast(1).any { it in names }

    fun reasonRisky(name: String): String? {
        val lower = name.lowercase()
        val e = ext(lower)
        val stem = lower.substringBeforeLast('.', lower)
        val innerExt = ext(stem)
        if (e in setOf("apk", "exe", "scr", "bat", "cmd", "vbs", "msi", "pif", "jar", "xapk", "apks") && innerExt in DOC_EXT)
            return "امتداد مزدوج (.$innerExt.$e) يخدع بإنه ملف عادي"
        if (e in RISKY_EXT)
            return "ملف تنفيذي (.$e) ما يشتغل على الموبايل وغالباً مصدره مشبوه"
        return null
    }

    /** Returns the junk type for a file, or null when the file should be left alone. */
    fun classifyFile(relPath: String, size: Long): JunkType? {
        if (isProtected(relPath)) return null
        val name = relPath.substringAfterLast('/')
        val lower = name.lowercase()
        val e = ext(lower)
        if (reasonRisky(name) != null) return JunkType.RISKY
        if (lower.startsWith(".trashed-") || lower.startsWith(".pending-") || inDir(relPath, TRASH_DIRS)) return JunkType.TRASH
        if (lower.startsWith(".thumbdata") || lower == "thumbs.db" || inDir(relPath, THUMB_DIRS)) return JunkType.THUMBS
        if (e in PARTIAL_EXT) return JunkType.PARTIAL
        if (e == "apk" || e == "xapk" || e == "apks") return JunkType.APK
        if (e == "log" || e == "trace") return JunkType.LOG
        if (e in TEMP_EXT || lower.endsWith("~")) return JunkType.TEMP
        if (size >= largeBytes) return JunkType.LARGE
        return null
    }
}
