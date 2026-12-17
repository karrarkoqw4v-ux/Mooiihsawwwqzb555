package com.devicecare.app.storage

import android.os.Environment
import com.devicecare.app.engine.JunkClassifier
import com.devicecare.app.engine.JunkType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

data class FoundFile(
    val path: String,
    val rel: String,
    val size: Long,
    val type: JunkType,
    val note: String? = null,
    val isDir: Boolean = false,
    val modified: Long = 0L,
) {
    val name: String get() = rel.substringAfterLast('/')
}

data class ScanResult(val items: List<FoundFile>, val filesSeen: Int, val storageRoot: String)

/** Walks shared storage and reports leftovers. Nothing is deleted here. */
object FileScanner {
    private const val MAX_FILES = 800_000
    private const val DUP_MIN = 1024L * 1024
    private const val HEAD = 64 * 1024

    fun root(): File = Environment.getExternalStorageDirectory()

    suspend fun scan(
        want: Set<JunkType>,
        root: File = root(),
        onProgress: (Int) -> Unit = {},
    ): ScanResult = withContext(Dispatchers.IO) {
        val rootPath = root.absolutePath
        val found = ArrayList<FoundFile>()
        val dupCandidates = HashMap<Long, MutableList<File>>()
        val stack = ArrayDeque<File>()
        stack.addLast(root)
        var seen = 0
        while (stack.isNotEmpty() && seen < MAX_FILES) {
            coroutineContext.ensureActive()
            val dir = stack.removeLast()
            val rel = dir.absolutePath.removePrefix(rootPath).trim('/')
            if (rel.isNotEmpty() && JunkClassifier.isProtected(rel)) continue
            if (rel.isNotEmpty() && try { Files.isSymbolicLink(dir.toPath()) } catch (e: Exception) { true }) continue
            val children = dir.listFiles() ?: continue
            if (children.isEmpty() && rel.isNotEmpty() && JunkType.EMPTY_DIR in want) {
                found.add(FoundFile(dir.absolutePath, rel, 0, JunkType.EMPTY_DIR, "مجلد فارغ", true, dir.lastModified()))
                continue
            }
            for (c in children) {
                if (c.isDirectory) {
                    stack.addLast(c)
                    continue
                }
                seen++
                if (seen % 500 == 0) onProgress(seen)
                val crel = c.absolutePath.removePrefix(rootPath).trim('/')
                val size = c.length()
                val type = JunkClassifier.classifyFile(crel, size)
                if (type != null) {
                    if (type in want) {
                        val note = if (type == JunkType.RISKY) JunkClassifier.reasonRisky(c.name) else null
                        found.add(FoundFile(c.absolutePath, crel, size, type, note, false, c.lastModified()))
                    }
                } else if (JunkType.DUPLICATE in want && size >= DUP_MIN) {
                    dupCandidates.getOrPut(size) { ArrayList() }.add(c)
                }
            }
        }
        onProgress(seen)
        if (JunkType.DUPLICATE in want) found.addAll(findDuplicates(dupCandidates, rootPath))
        ScanResult(found.sortedByDescending { it.size }, seen, rootPath)
    }

    private suspend fun findDuplicates(bySize: Map<Long, List<File>>, rootPath: String): List<FoundFile> {
        val out = ArrayList<FoundFile>()
        for ((size, files) in bySize) {
            if (files.size < 2 || files.size > 60) continue
            coroutineContext.ensureActive()
            val groups = HashMap<String, MutableList<File>>()
            for (f in files) {
                val fp = fingerprint(f, size) ?: continue
                groups.getOrPut(fp) { ArrayList() }.add(f)
            }
            for (g in groups.values) {
                if (g.size < 2) continue
                val keep = g.minByOrNull { it.lastModified() }!!
                for (f in g) {
                    if (f == keep) continue
                    out.add(
                        FoundFile(
                            f.absolutePath, f.absolutePath.removePrefix(rootPath).trim('/'), size, JunkType.DUPLICATE,
                            "نسخة مطابقة لـ ${keep.name}", false, f.lastModified(),
                        )
                    )
                }
            }
        }
        return out
    }

    /** size + SHA-1 of the first and last 64 KB: cheap and reliable enough to propose copies for review. */
    private fun fingerprint(f: File, size: Long): String? = try {
        RandomAccessFile(f, "r").use { raf ->
            val md = MessageDigest.getInstance("SHA-1")
            val buf = ByteArray(HEAD)
            var n = raf.read(buf)
            if (n > 0) md.update(buf, 0, n)
            if (size > HEAD * 2) {
                raf.seek(size - HEAD)
                n = raf.read(buf)
                if (n > 0) md.update(buf, 0, n)
            }
            md.digest().joinToString("") { "%02x".format(it) }
        }
    } catch (e: Exception) {
        null
    }
}
