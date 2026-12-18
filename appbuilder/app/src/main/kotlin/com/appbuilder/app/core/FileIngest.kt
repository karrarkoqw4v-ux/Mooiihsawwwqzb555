package com.appbuilder.app.core

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.zip.ZipInputStream

object FileIngest {

    /** يسحب ملف zip حقيقياً من المعرض ويفكه داخل مجلد المشروع. */
    fun extractZip(ctx: Context, uri: Uri, destDir: File): Int {
        destDir.deleteRecursively()
        destDir.mkdirs()
        var count = 0
        ctx.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val outFile = File(destDir, entry.name)
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        outFile.outputStream().use { zis.copyTo(it) }
                        count++
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return count
    }

    /** ينسخ عدة ملفات مختارة (HTML/CSS/JS) فعلياً إلى مجلد المشروع، محافظاً على أسمائها. */
    fun copyFiles(ctx: Context, uris: List<Uri>, destDir: File, clearFirst: Boolean = false): List<File> {
        if (clearFirst) destDir.deleteRecursively()
        destDir.mkdirs()
        val saved = mutableListOf<File>()
        for (uri in uris) {
            val name = queryFileName(ctx, uri) ?: continue
            val target = File(destDir, name)
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { input.copyTo(it) }
            }
            saved.add(target)
        }
        return saved
    }

    fun copySingleFile(ctx: Context, uri: Uri, target: File): Boolean {
        target.parentFile?.mkdirs()
        return ctx.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { input.copyTo(it) }
            true
        } ?: false
    }

    private fun queryFileName(ctx: Context, uri: Uri): String? {
        var name: String? = null
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && idx >= 0) name = c.getString(idx)
        }
        return name ?: uri.lastPathSegment
    }
}
