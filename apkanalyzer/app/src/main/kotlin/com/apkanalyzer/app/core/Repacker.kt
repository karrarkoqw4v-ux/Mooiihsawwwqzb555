package com.apkanalyzer.app.core

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Zips the extracted, possibly-edited directory back into a real, installable (unsigned) APK. */
object Repacker {
    /** Old signature files are dropped: a modified APK cannot keep the original developer's
     * signature — it must be re-signed, same as any other rebuild tool. */
    private fun isOldSignature(rel: String): Boolean {
        if (!rel.startsWith("META-INF/")) return false
        val n = rel.substringAfterLast('/')
        return n == "MANIFEST.MF" || n.endsWith(".SF") || n.endsWith(".RSA") || n.endsWith(".DSA") || n.endsWith(".EC")
    }

    fun repack(extractedDir: File, outApk: File) {
        outApk.parentFile?.mkdirs()
        if (outApk.exists()) outApk.delete()
        ZipOutputStream(outApk.outputStream().buffered()).use { zos ->
            val root = extractedDir.toPath()
            extractedDir.walkTopDown().filter { it.isFile }.sortedBy { it.path }.forEach { f ->
                val rel = root.relativize(f.toPath()).toString().replace(File.separatorChar, '/')
                if (isOldSignature(rel)) return@forEach
                val entry = ZipEntry(rel)
                val bytes = f.readBytes()
                // AndroidManifest.xml and resources.arsc must stay byte-for-byte STORED in some
                // tools' expectations; plain DEFLATED for everything works fine for apksig/PackageManager.
                entry.method = ZipEntry.DEFLATED
                zos.putNextEntry(entry)
                zos.write(bytes)
                zos.closeEntry()
            }
        }
    }
}
