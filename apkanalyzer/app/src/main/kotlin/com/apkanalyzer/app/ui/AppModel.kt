package com.apkanalyzer.app.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apkanalyzer.app.core.ApkInfo
import com.apkanalyzer.app.core.ApkLoader
import com.apkanalyzer.app.core.DexTool
import com.apkanalyzer.app.core.FsEntry
import com.apkanalyzer.app.core.Repacker
import com.apkanalyzer.app.core.SignerTool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class Screen { HOME, DASHBOARD, FILES, EDITOR }

class AppModel(app: Application) : AndroidViewModel(app) {
    var screen by mutableStateOf(Screen.HOME)
    var busy by mutableStateOf(false)
    var busyText by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
    var toast by mutableStateOf<String?>(null)

    var info by mutableStateOf<ApkInfo?>(null)
    var entries by mutableStateOf<List<FsEntry>>(emptyList())
    var dexClassCounts by mutableStateOf<Map<String, Int>>(emptyMap())
    var disassembled by mutableStateOf(false)

    var openPath by mutableStateOf<String?>(null)
    var openText by mutableStateOf("")

    private val workDir get() = ApkLoader.workDir(getApplication())
    private val extractedDir get() = File(workDir, "extracted")
    private val apkFile get() = File(workDir, "original.apk")

    fun load(uri: Uri) {
        error = null
        busy = true; busyText = t("جاري قراءة الملف…", "Reading the file…")
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val apk = ApkLoader.copyUriToFile(getApplication(), uri)
                    val list = ApkLoader.extract(apk, extractedDir)
                    val dexNames = DexTool.findDexFiles(extractedDir).map { it.name }
                    val parsed = ApkLoader.readInfo(getApplication(), apk.path, dexNames)
                    withContext(Dispatchers.Main) {
                        entries = list
                        info = parsed
                        dexClassCounts = emptyMap()
                        disassembled = false
                    }
                }
                if (info == null) error = t("ما قدرت أقرأ هذا الملف كـ APK صحيح.", "Could not read this file as a valid APK.")
                else screen = Screen.DASHBOARD
            } catch (e: Exception) {
                error = "${e.javaClass.simpleName}: ${e.message}"
            } finally {
                busy = false
            }
        }
    }

    fun disassembleAll() {
        val dexFiles = DexTool.findDexFiles(extractedDir)
        if (dexFiles.isEmpty()) { error = t("ما لقيت ملف classes.dex بداخل هذا APK.", "No classes.dex found in this APK."); return }
        busy = true; busyText = t("جاري تفكيك الشفرة إلى smali…", "Disassembling code to smali…")
        viewModelScope.launch {
            try {
                val counts = withContext(Dispatchers.IO) {
                    val out = HashMap<String, Int>()
                    dexFiles.forEach { dex ->
                        val outDir = File(extractedDir, "smali_" + dex.nameWithoutExtension)
                        out[dex.name] = DexTool.disassemble(dex, outDir)
                    }
                    out
                }
                dexClassCounts = counts
                disassembled = true
                // refresh entry list to include the new smali files for the file browser
                entries = extractedDir.walkTopDown().filter { it.isFile }.map {
                    val rel = extractedDir.toPath().relativize(it.toPath()).toString().replace(File.separatorChar, '/')
                    FsEntry(rel, false, it.length())
                }.toList().sortedBy { it.relPath }
                toast = t("تم: ${counts.values.sum()} صنف", "Done: ${counts.values.sum()} classes")
            } catch (e: Exception) {
                error = "${e.javaClass.simpleName}: ${e.message}"
            } finally { busy = false }
        }
    }

    fun openFile(relPath: String) {
        try {
            openPath = relPath
            openText = File(extractedDir, relPath).readText()
            screen = Screen.EDITOR
        } catch (e: Exception) {
            error = t("ما قدرت أفتح هذا الملف كنص.", "Could not open this file as text.") + " (${e.message})"
        }
    }

    fun saveOpenFile(newText: String) {
        val p = openPath ?: return
        File(extractedDir, p).writeText(newText)
        openText = newText
        toast = t("انحفظ", "Saved")
    }

    fun rebuildAndSign(onReady: (File) -> Unit) {
        val dexFiles = DexTool.findDexFiles(extractedDir)
        if (dexFiles.size > 1) {
            error = t(
                "هذا التطبيق متعدد الملفات (multidex: ${dexFiles.size} ملفات). إعادة البناء من smali مدعومة الآن فقط للتطبيقات ذات classes.dex واحد.",
                "This app is multidex (${dexFiles.size} dex files). Rebuilding from smali is only supported for single-dex apps right now.",
            )
            return
        }
        val smaliDir = dexFiles.firstOrNull()?.let { File(extractedDir, "smali_" + it.nameWithoutExtension) }
        busy = true; busyText = t("جاري إعادة البناء والتوقيع…", "Rebuilding and signing…")
        viewModelScope.launch {
            try {
                val signed = withContext(Dispatchers.IO) {
                    if (smaliDir != null && smaliDir.exists() && smaliDir.walkTopDown().any { it.extension == "smali" }) {
                        DexTool.assemble(smaliDir, dexFiles.first())
                    }
                    val unsigned = File(workDir, "rebuilt_unsigned.apk")
                    Repacker.repack(extractedDir, unsigned)
                    val signed = File(workDir, "rebuilt_signed.apk")
                    SignerTool.sign(getApplication(), unsigned, signed, info?.minSdk ?: 26)
                    signed
                }
                onReady(signed)
            } catch (e: Exception) {
                error = "${e.javaClass.simpleName}: ${e.message}"
            } finally { busy = false }
        }
    }
}
