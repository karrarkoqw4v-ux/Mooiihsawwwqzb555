package com.apkanalyzer.app.core

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

/** Everything here reads real bytes from a real APK file. Nothing is simulated. */
object ApkLoader {

    fun workDir(ctx: Context): File = File(ctx.filesDir, "work").also { it.mkdirs() }

    fun copyUriToFile(ctx: Context, uri: Uri): File {
        val dir = workDir(ctx)
        dir.listFiles()?.forEach { it.deleteRecursively() }
        val dest = File(dir, "original.apk")
        ctx.contentResolver.openInputStream(uri)!!.use { input ->
            dest.outputStream().use { out -> input.copyTo(out) }
        }
        return dest
    }

    /** Full zip extraction: every entry in the APK, written to [destDir] as real files. */
    fun extract(apk: File, destDir: File): List<FsEntry> {
        destDir.deleteRecursively()
        destDir.mkdirs()
        val entries = ArrayList<FsEntry>()
        ZipFile(apk).use { zip ->
            val en = zip.entries()
            while (en.hasMoreElements()) {
                val e = en.nextElement()
                val out = File(destDir, e.name)
                if (e.isDirectory) {
                    out.mkdirs()
                } else {
                    out.parentFile?.mkdirs()
                    zip.getInputStream(e).use { input -> out.outputStream().use { o -> input.copyTo(o) } }
                    entries.add(FsEntry(e.name, false, out.length()))
                }
            }
        }
        return entries.sortedBy { it.relPath }
    }

    /** Reads the manifest, components and signature using Android's own package parser — the
     * same code the system uses to install the app, so this is never guesswork. */
    fun readInfo(ctx: Context, apkPath: String, dexFiles: List<String>): ApkInfo? {
        val pm = ctx.packageManager
        var flags = PackageManager.GET_PERMISSIONS or PackageManager.GET_ACTIVITIES or
            PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS
        flags = flags or if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
        val pkg = pm.getPackageArchiveInfo(apkPath, flags) ?: return null
        pkg.applicationInfo?.sourceDir = apkPath
        pkg.applicationInfo?.publicSourceDir = apkPath
        val label = try { pkg.applicationInfo?.loadLabel(pm)?.toString() } catch (e: Exception) { null } ?: pkg.packageName

        val sha256 = try {
            val certs = if (Build.VERSION.SDK_INT >= 28) {
                val info = pkg.signingInfo
                info?.apkContentsSigners ?: info?.signingCertificateHistory
            } else @Suppress("DEPRECATION") pkg.signatures
            certs?.firstOrNull()?.let { sig ->
                val md = MessageDigest.getInstance("SHA-256")
                md.digest(sig.toByteArray()).joinToString(":") { b -> "%02X".format(b) }
            }
        } catch (e: Exception) { null }

        return ApkInfo(
            label = label,
            packageName = pkg.packageName ?: "?",
            versionName = pkg.versionName,
            versionCode = if (Build.VERSION.SDK_INT >= 28) pkg.longVersionCode else @Suppress("DEPRECATION") pkg.versionCode.toLong(),
            minSdk = if (Build.VERSION.SDK_INT >= 24) pkg.applicationInfo?.minSdkVersion ?: 0 else 0,
            targetSdk = pkg.applicationInfo?.targetSdkVersion ?: 0,
            permissions = pkg.requestedPermissions?.toList() ?: emptyList(),
            activities = pkg.activities?.map { it.name } ?: emptyList(),
            services = pkg.services?.map { it.name } ?: emptyList(),
            receivers = pkg.receivers?.map { it.name } ?: emptyList(),
            providers = pkg.providers?.map { it.name } ?: emptyList(),
            signatureSha256 = sha256,
            fileSizeBytes = File(apkPath).length(),
            dexFiles = dexFiles,
        )
    }
}
