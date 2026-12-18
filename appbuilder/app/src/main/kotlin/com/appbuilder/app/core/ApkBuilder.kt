package com.appbuilder.app.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.util.zip.ZipFile

/**
 * خط بناء حقيقي لمشروع "ويب": يفك قالب WebView الجاهز (shell_template.apk)، يستبدل ملفات
 * الويب المرفوعة، يضع الأيقونة الحقيقية، يعدّل AndroidManifest.xml الثنائي باسم الحزمة
 * واسم التطبيق فعلياً (عبر AxmlEditor)، يعيد التعبئة، ثم يوقّع بمفتاح حقيقي جديد.
 *
 * قيد صريح: مسار "Kotlin + APK" لا يترجم كود Kotlin مصدري داخل الهاتف (يحتاج سلسلة أدوات
 * بناء أندرويد كاملة غير ممكنة هنا)؛ هذا المسار يقبل ملف APK جاهزاً ويعيد تسميته فقط
 * (اسم التطبيق + اسم الحزمة + الأيقونة) بنفس أداة AxmlEditor.
 */
object ApkBuilder {

    sealed class Step(val label: String) {
        object Prepare : Step("تجهيز ملفات القالب")
        object InjectAssets : Step("نسخ ملفات تطبيقك الحقيقية")
        object InjectIcon : Step("تثبيت الأيقونة")
        object PatchManifest : Step("تعديل اسم التطبيق واسم الحزمة داخل الملف الثنائي")
        object Repack : Step("إعادة تعبئة الحزمة (ZIP)")
        object Sign : Step("توقيع النسخة بمفتاح حقيقي جديد")
        object Done : Step("اكتمل البناء")
    }

    class BuildException(message: String) : Exception(message)

    fun buildFromWeb(
        ctx: Context,
        project: AppProject,
        webFilesDir: File,
        iconFile: File?,
        onStep: (Step) -> Unit
    ): File {
        onStep(Step.Prepare)
        val work = File(ctx.cacheDir, "build_${project.id}_${System.currentTimeMillis()}")
        work.deleteRecursively()
        work.mkdirs()
        val extracted = File(work, "extracted")
        extractZip(readTemplateApk(ctx), extracted)

        onStep(Step.InjectAssets)
        val wwwDir = File(extracted, "assets/www")
        wwwDir.deleteRecursively()
        wwwDir.mkdirs()
        if (webFilesDir.exists()) {
            webFilesDir.copyRecursively(wwwDir, overwrite = true)
        }
        if (!File(wwwDir, "index.html").exists()) {
            // لا يوجد index.html حقيقي؛ لا نتظاهر بنجاح — نكتب صفحة توضيحية صادقة فقط.
            File(wwwDir, "index.html").writeText(
                "<html><body style='font-family:sans-serif;padding:24px'>" +
                    "<h3>لم يتم رفع index.html</h3><p>ارفع ملفات HTML/CSS/JS تحتوي index.html لإكمال البناء بشكل صحيح.</p>" +
                    "</body></html>"
            )
        }
        writeConfig(extracted, project)

        onStep(Step.InjectIcon)
        if (iconFile != null && iconFile.exists()) injectIcon(extracted, iconFile)

        onStep(Step.PatchManifest)
        patchManifest(extracted, project)

        onStep(Step.Repack)
        val unsigned = File(work, "unsigned.apk")
        Repacker.repack(extracted, unsigned)

        onStep(Step.Sign)
        val outDir = ProjectStore.outputDir(ctx, UserStore.currentUser(ctx) ?: "unknown", project)
        val signed = File(outDir, "${sanitize(project.appName)}_v${project.versionName}.apk")
        SignerTool.sign(ctx, unsigned, signed, minSdk = 24)

        onStep(Step.Done)
        work.deleteRecursively()
        return signed
    }

    /** إعادة تسمية APK مرفوع فعلياً (الاسم/الحزمة/الأيقونة) دون محاولة ترجمة أي كود مصدري. */
    fun rebrandUploadedApk(
        ctx: Context,
        project: AppProject,
        uploadedApk: File,
        iconFile: File?,
        oldPackageName: String,
        oldLabel: String,
        oldVersionName: String,
        onStep: (Step) -> Unit
    ): File {
        onStep(Step.Prepare)
        val work = File(ctx.cacheDir, "rebrand_${project.id}_${System.currentTimeMillis()}")
        work.deleteRecursively()
        work.mkdirs()
        val extracted = File(work, "extracted")
        extractZip(uploadedApk, extracted)

        onStep(Step.InjectIcon)
        if (iconFile != null && iconFile.exists()) injectIcon(extracted, iconFile)

        onStep(Step.PatchManifest)
        val manifestFile = File(extracted, "AndroidManifest.xml")
        if (!manifestFile.exists()) throw BuildException("لا يوجد AndroidManifest.xml داخل الملف المرفوع")
        val original = manifestFile.readBytes()
        val replacements = mutableMapOf(
            oldPackageName to project.packageName,
            oldVersionName to project.versionName
        )
        if (oldLabel.isNotBlank()) replacements[oldLabel] = project.appName
        val patched = AxmlEditor.replaceStrings(original, replacements)
        manifestFile.writeBytes(patched)

        onStep(Step.Repack)
        val unsigned = File(work, "unsigned.apk")
        Repacker.repack(extracted, unsigned)

        onStep(Step.Sign)
        val outDir = ProjectStore.outputDir(ctx, UserStore.currentUser(ctx) ?: "unknown", project)
        val signed = File(outDir, "${sanitize(project.appName)}_v${project.versionName}.apk")
        SignerTool.sign(ctx, unsigned, signed, minSdk = 24)

        onStep(Step.Done)
        work.deleteRecursively()
        return signed
    }

    private fun readTemplateApk(ctx: Context): File {
        val out = File(ctx.cacheDir, "shell_template.apk")
        ctx.assets.open("shell_template.apk").use { input ->
            out.outputStream().use { input.copyTo(it) }
        }
        return out
    }

    private fun extractZip(zip: File, dest: File) {
        dest.mkdirs()
        ZipFile(zip).use { zf ->
            val entries = zf.entries()
            while (entries.hasMoreElements()) {
                val e = entries.nextElement()
                val outFile = File(dest, e.name)
                if (e.isDirectory) { outFile.mkdirs(); continue }
                outFile.parentFile?.mkdirs()
                zf.getInputStream(e).use { input -> outFile.outputStream().use { input.copyTo(it) } }
            }
        }
    }

    private fun writeConfig(extracted: File, project: AppProject) {
        val perms = PermissionCatalog.all.associate { it.key to (it.key in project.permissions) }
        val json = org.json.JSONObject()
            .put("appName", project.appName)
            .put("entryFile", "index.html")
            .put("permissions", org.json.JSONObject(perms))
            .put("updateCheckUrl", project.updateCheckUrl)
            .put("updateMessageHtml", project.updateMessageHtml)
        File(extracted, "assets/config.json").writeText(json.toString())
    }

    private fun injectIcon(extracted: File, iconFile: File) {
        val src = BitmapFactory.decodeFile(iconFile.path) ?: return
        val sizes = mapOf("mdpi" to 48, "hdpi" to 72, "xhdpi" to 96, "xxhdpi" to 144, "xxxhdpi" to 192)
        for ((density, size) in sizes) {
            val dir = File(extracted, "res/mipmap-$density")
            if (!dir.exists()) continue
            val scaled = Bitmap.createScaledBitmap(src, size, size, true)
            for (name in listOf("ic_launcher.png", "ic_launcher_round.png")) {
                val f = File(dir, name)
                if (f.exists()) {
                    f.outputStream().use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            }
        }
    }

    private fun patchManifest(extracted: File, project: AppProject) {
        val manifestFile = File(extracted, "AndroidManifest.xml")
        val original = manifestFile.readBytes()
        val replacements = mapOf(
            "com.appbuilder.genplaceholder" to project.packageName,
            "APPBUILDER_LABEL_PLACEHOLDER_TOKEN_0001" to project.appName,
            "APPBUILDER_VERSION_PLACEHOLDER_TOKEN_0001" to project.versionName
        )
        val patched = AxmlEditor.replaceStrings(original, replacements)
        manifestFile.writeBytes(patched)
    }

    private fun sanitize(name: String): String = name.replace(Regex("[^A-Za-z0-9_\\-\\u0600-\\u06FF]"), "_")
}
