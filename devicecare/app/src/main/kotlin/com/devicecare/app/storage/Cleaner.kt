package com.devicecare.app.storage

import android.content.Context
import android.media.MediaScannerConnection
import com.devicecare.app.engine.JunkClassifier
import com.devicecare.app.engine.JunkType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import kotlin.coroutines.coroutineContext

data class DeleteResult(val deleted: Int, val freed: Long, val failed: List<String>)

/** Deletes only what the user confirmed, and only inside shared storage (never Android/). */
object Cleaner {
    private const val SECURE_MAX = 64L * 1024 * 1024

    suspend fun delete(
        ctx: Context,
        items: List<FoundFile>,
        secure: Boolean,
        onProgress: (Int, Int) -> Unit = { _, _ -> },
    ): DeleteResult = withContext(Dispatchers.IO) {
        val root = FileScanner.root().canonicalFile
        var deleted = 0
        var freed = 0L
        val failed = ArrayList<String>()
        val touched = ArrayList<String>()
        items.forEachIndexed { i, it ->
            coroutineContext.ensureActive()
            val f = File(it.path)
            val ok = try {
                val canon = f.canonicalFile
                val rel = canon.path.removePrefix(root.path).trim('/')
                val inside = canon.path.startsWith(root.path + "/") && !JunkClassifier.isProtected(rel)
                when {
                    !inside || !f.exists() -> false
                    it.type == JunkType.EMPTY_DIR -> f.isDirectory && f.list()?.isEmpty() == true && f.delete()
                    f.isDirectory -> false
                    else -> {
                        val size = f.length()
                        if (secure && size <= SECURE_MAX) overwrite(f, size)
                        val r = f.delete()
                        if (r) freed += size
                        r
                    }
                }
            } catch (e: Exception) {
                false
            }
            if (ok) {
                deleted++
                touched.add(it.path)
            } else failed.add(it.path)
            if (i % 20 == 0) onProgress(i + 1, items.size)
        }
        onProgress(items.size, items.size)
        // let the gallery / media database forget the removed files
        touched.chunked(400).forEach { MediaScannerConnection.scanFile(ctx, it.toTypedArray(), null, null) }
        DeleteResult(deleted, freed, failed)
    }

    /** Best effort: replaces the content with zeros before unlinking (flash wear-levelling may keep old blocks). */
    private fun overwrite(f: File, size: Long) {
        try {
            RandomAccessFile(f, "rw").use { raf ->
                val zeros = ByteArray(64 * 1024)
                var left = size
                raf.seek(0)
                while (left > 0) {
                    val n = minOf(left, zeros.size.toLong()).toInt()
                    raf.write(zeros, 0, n)
                    left -= n
                }
                raf.fd.sync()
            }
        } catch (e: Exception) {
            // ignore: deletion still proceeds
        }
    }

    /** This app's own cache directories. */
    suspend fun clearOwnCache(ctx: Context): Long = withContext(Dispatchers.IO) {
        var freed = 0L
        listOfNotNull(ctx.cacheDir, ctx.externalCacheDir).forEach { dir ->
            dir.listFiles()?.forEach { freed += deleteRecursive(it) }
        }
        freed
    }

    private fun deleteRecursive(f: File): Long {
        var n = 0L
        if (f.isDirectory) f.listFiles()?.forEach { n += deleteRecursive(it) } else n += f.length()
        f.delete()
        return n
    }

    fun ownCacheSize(ctx: Context): Long =
        listOfNotNull(ctx.cacheDir, ctx.externalCacheDir).sumOf { size(it) }

    private fun size(f: File): Long =
        if (f.isDirectory) (f.listFiles()?.sumOf { size(it) } ?: 0L) else f.length()
}
